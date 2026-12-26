package software.ulpgc.presence.infrastructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrackingServiceTest {
    private static final Instant NOW = Instant.parse("2027-01-04T12:00:00Z");
    private static final Instant DEACTIVATION = Instant.parse("2027-01-04T10:00:00Z");
    private final Map<String, Optional<Instant>> knownEmployees = Map.of("U101", Optional.empty(), "U102", Optional.of(DEACTIVATION));
    private final Map<String, Boolean> knownBuildings = Map.of("A20", true, "A21", false);
    @TempDir
    private Path directory;
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        startAt(NOW);
    }

    @AfterEach
    void stopService() {
        client.close();
        app.stop();
    }

    @Test
    void respondsToHealthCheckAndIdentifiesTheNode() throws Exception {
        HttpResponse<String> response = get("/health");
        assertEquals(200, response.statusCode());
        assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
    }

    @Test
    void registersADeviceClockingWithTheServerTime() throws Exception {
        HttpResponse<String> response = clock("U101", "A20", "IN");
        JsonObject event = JsonParser.parseString(response.body()).getAsJsonObject();
        assertEquals(201, response.statusCode());
        assertEquals("{\"id\":" + event.get("id") + ",\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"sequence\":1,\"ts\":\"2027-01-04T12:00:00Z\",\"type\":\"IN\",\"origin\":\"DEVICE\"}", response.body());
        assertResponse(200, "{\"inside\":true,\"lastEvent\":" + event + "}", get("/tracking/employees/U101/state"));
    }

    @Test
    void registersPastManualClockings() throws Exception {
        assertEquals(201, clockAt("U101", "IN", "2027-01-04T08:00:00Z").statusCode());
        HttpResponse<String> exit = clockAt("U101", "OUT", "2027-01-04T11:00:00+01:00");
        assertEquals(201, exit.statusCode());
        assertTrue(exit.body().contains("\"ts\":\"2027-01-04T10:00:00Z\""));
        assertTrue(exit.body().contains("\"origin\":\"MANUAL\""));
        assertResponse(200, "{\"inside\":false,\"lastEvent\":" + exit.body() + "}", get("/tracking/employees/U101/state"));
    }

    @Test
    void aForgottenExitIsCorrectedWithoutChangingTheOriginalEvents() throws Exception {
        String entry = clockAt("U101", "IN", "2027-01-03T08:00:00Z").body();
        assertFailure(409, "DUPLICATE_CLOCK_IN", clock("U101", "A20", "IN"));
        String exit = clockAt("U101", "OUT", "2027-01-03T16:00:00Z").body();
        String newEntry = clock("U101", "A20", "IN").body();
        assertResponse(200, "{\"events\":[" + String.join(",", entry, exit, newEntry) + "]}", get("/tracking/employees/U101/events"));
    }

    @Test
    void rejectsInconsistentClockingsWithoutChangingTheHistory() throws Exception {
        assertFailure(409, "CLOCK_OUT_WITHOUT_CLOCK_IN", clock("U101", "A20", "OUT"));
        assertFailure(409, "EVENT_IN_FUTURE", clockAt("U101", "IN", "2027-01-04T12:00:01Z"));
        assertResponse(200, "{\"events\":[]}", get("/tracking/employees/U101/events"));
        String entry = clockAt("U101", "IN", "2027-01-04T08:00:00Z").body();
        assertFailure(409, "DUPLICATE_CLOCK_IN", clock("U101", "A20", "IN"));
        assertFailure(409, "EVENT_OUT_OF_ORDER", clockAt("U101", "OUT", "2027-01-04T07:59:59Z"));
        assertResponse(200, "{\"events\":[" + entry + "]}", get("/tracking/employees/U101/events"));
    }

    @Test
    void rejectsUnknownOrInactiveEmployeesAndBuildings() throws Exception {
        assertFailure(404, "EMPLOYEE_NOT_FOUND", clock("U999", "A20", "IN"));
        assertFailure(404, "BUILDING_NOT_FOUND", clock("U101", "A99", "IN"));
        assertFailure(409, "EMPLOYEE_INACTIVE", clock("U102", "A20", "IN"));
        assertFailure(409, "BUILDING_INACTIVE", clock("U101", "A21", "IN"));
        assertFailure(404, "EMPLOYEE_NOT_FOUND", get("/tracking/employees/U999/state"));
        assertFailure(404, "EMPLOYEE_NOT_FOUND", get("/tracking/employees/U999/events"));
    }

    @Test
    void aDeactivatedEmployeeCanLeaveButNotEnterAgain() throws Exception {
        assertEquals(201, clockAt("U102", "IN", "2027-01-04T08:00:00Z").statusCode());
        assertEquals(201, clock("U102", "A21", "OUT").statusCode());
        assertFailure(409, "EMPLOYEE_INACTIVE", clockAt("U102", "IN", "2027-01-04T10:00:00Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "{", "{}",
            "{\"employeeId\":\"U101\",\"buildingId\":\"A20\"}",
            "{\"employeeId\":\"U101\",\"type\":\"IN\"}",
            "{\"buildingId\":\"A20\",\"type\":\"IN\"}",
            "{\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"type\":\"in\"}",
            "{\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"type\":\"IN\",\"ts\":\"yesterday\"}"
    })
    void rejectsInvalidRequests(String body) throws Exception {
        assertFailure(400, "INVALID_REQUEST", post("/tracking/events", body));
        assertFailure(400, "INVALID_REQUEST", post("/tracking/events/manual", body));
        assertResponse(200, "{\"events\":[]}", get("/tracking/employees/U101/events"));
    }

    @Test
    void rejectsADateSentToTheDeviceRoute() throws Exception {
        assertFailure(400, "INVALID_REQUEST", post("/tracking/events", manualBody("U101", "IN", "2027-01-04T08:00:00Z")));
        assertFailure(400, "INVALID_REQUEST", post("/tracking/events/manual", "{\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"type\":\"IN\"}"));
    }

    @Test
    void acceptsOnlyOneOfManySimultaneousEntries() throws Exception {
        List<Integer> statuses = IntStream.range(0, 12)
                .mapToObj(i -> client.sendAsync(requestTo("/tracking/events", deviceBody("U101", "A20", "IN")), HttpResponse.BodyHandlers.ofString()))
                .toList().stream()
                .map(response -> response.join().statusCode())
                .toList();
        assertEquals(1, statuses.stream().filter(status -> status == 201).count());
        assertEquals(11, statuses.stream().filter(status -> status == 409).count());
    }

    @Test
    void continuesTheSequenceAfterRestarting() throws Exception {
        clock("U101", "A20", "IN");
        String state = get("/tracking/employees/U101/state").body();
        app.stop();
        startAt(NOW.plus(Duration.ofHours(4)));
        assertResponse(200, state, get("/tracking/employees/U101/state"));
        assertTrue(clock("U101", "A20", "OUT").body().contains("\"sequence\":2"));
    }

    @Test
    void reportsAnUnavailableServiceWithoutRegistering() throws Exception {
        app.stop();
        start(id -> {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }, NOW);
        assertFailure(503, "SERVICE_UNAVAILABLE", clock("U101", "A20", "IN"));
        app.stop();
        startAt(NOW);
        assertResponse(200, "{\"inside\":false}", get("/tracking/employees/U101/state"));
    }

    private void startAt(Instant instant) {
        start(id -> Optional.ofNullable(knownEmployees.get(id.value())).map(deactivatedAt -> new Employee(id, deactivatedAt)), instant);
    }

    private void start(EmployeeService employees, Instant instant) {
        app = new TrackingService(
                "node-test",
                SqliteEventStore.at(directory.resolve("tracking.db")),
                employees,
                id -> Optional.ofNullable(knownBuildings.get(id.value())).map(active -> new Building(id, active)),
                Clock.fixed(instant, ZoneOffset.UTC)
        ).createApp().start("127.0.0.1", 0);
    }

    private HttpResponse<String> clock(String employee, String building, String type) throws Exception {
        return post("/tracking/events", deviceBody(employee, building, type));
    }

    private HttpResponse<String> clockAt(String employee, String type, String ts) throws Exception {
        return post("/tracking/events/manual", manualBody(employee, type, ts));
    }

    private String deviceBody(String employee, String building, String type) {
        return "{\"employeeId\":\"" + employee + "\",\"buildingId\":\"" + building + "\",\"type\":\"" + type + "\"}";
    }

    private String manualBody(String employee, String type, String ts) {
        return "{\"employeeId\":\"" + employee + "\",\"buildingId\":\"A20\",\"type\":\"" + type + "\",\"ts\":\"" + ts + "\"}";
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertResponse(status, "{\"error\":\"" + error + "\"}", response);
    }

    private void assertResponse(int status, String body, HttpResponse<String> response) {
        assertEquals(body, response.body());
        assertEquals(status, response.statusCode());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(uriOf(path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return client.send(requestTo(path, body), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest requestTo(String path, String body) {
        return HttpRequest.newBuilder(uriOf(path)).POST(HttpRequest.BodyPublishers.ofString(body)).build();
    }

    private URI uriOf(String path) {
        return URI.create("http://127.0.0.1:" + app.port() + path);
    }
}
