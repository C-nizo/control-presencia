package software.ulpgc.presence.infrastructure;

import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryAssignmentStore;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryHolidayStore;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryScheduleStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static java.util.stream.Collectors.toMap;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ScheduleServiceTest {
    private static final String OFFICE = """
            {"name":"Office","type":"CONTINUOUS","workdays":["MONDAY","TUESDAY"],"slots":[{"start":"08:00","end":"16:00"}]}""";
    private static final String SHOP = """
            {"name":"Shop","type":"SPLIT","workdays":["MONDAY"],"slots":[{"start":"09:00","end":"13:00"},{"start":"16:00","end":"20:00"}]}""";
    private static final String HOSPITAL = """
            {"name":"Hospital","type":"ROTATING","cycleStart":"2027-01-04","cycle":[{"type":"REGULAR","start":"22:00","end":"06:00"},{"type":"REST"},{"type":"GUARD","start":"08:00","end":"08:00"},{"type":"REST"}]}""";
    private final Map<String, Employee> knownEmployees = Stream.of(
            new Employee(new EmployeeId("U101"), Optional.empty()),
            new Employee(new EmployeeId("U102"), Optional.of(Instant.parse("2027-01-05T12:00:00Z")))
    ).collect(toMap(employee -> employee.id().value(), employee -> employee));
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        start(id -> Optional.ofNullable(knownEmployees.get(id.value())));
    }

    @AfterEach
    void stopService() {
        client.close();
        app.stop();
    }

    @Test
    void respondsToHealthCheckAndIdentifiesTheNode() throws Exception {
        HttpResponse<String> response = send("GET", "/health", "");
        assertEquals(200, response.statusCode());
        assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
    }

    @Test
    void createsAndRetrievesSchedules() throws Exception {
        HttpResponse<String> created = send("POST", "/schedules", HOSPITAL);
        assertEquals(201, created.statusCode());
        assertResponse(200, created.body(), send("GET", "/schedules/" + valueIn(created, "id"), ""));
        assertResponse(200, "{\"schedules\":[" + created.body() + "]}", send("GET", "/schedules", ""));
        assertFailure(404, "SCHEDULE_NOT_FOUND", send("GET", "/schedules/unknown", ""));
    }

    @Test
    void calculatesTheShiftsOfTheThreeExamples() throws Exception {
        assertEquals("""
                {"shifts":[{"date":"2027-01-04","type":"REGULAR","start":"2027-01-04T08:00:00Z","end":"2027-01-04T16:00:00Z"}]}""", expectedAfterAssigning(OFFICE, "2027-01-04", "2027-01-04"));
        restart();
        assertEquals("""
                {"shifts":[{"date":"2027-01-04","type":"REGULAR","start":"2027-01-04T09:00:00Z","end":"2027-01-04T13:00:00Z"},{"date":"2027-01-04","type":"REGULAR","start":"2027-01-04T16:00:00Z","end":"2027-01-04T20:00:00Z"}]}""", expectedAfterAssigning(SHOP, "2027-01-04", "2027-01-04"));
        restart();
        assertEquals("""
                {"shifts":[{"date":"2027-01-04","type":"REGULAR","start":"2027-01-04T22:00:00Z","end":"2027-01-05T06:00:00Z"},{"date":"2027-01-06","type":"GUARD","start":"2027-01-06T08:00:00Z","end":"2027-01-07T08:00:00Z"}]}""", expectedAfterAssigning(HOSPITAL, "2027-01-04", "2027-01-07"));
    }

    @Test
    void holidaysSuspendRegularShiftsButKeepGuards() throws Exception {
        assertResponse(201, "{\"date\":\"2027-01-06\",\"name\":\"Epiphany\"}", addHoliday("2027-01-06", "Epiphany"));
        assertEquals(201, addHoliday("2027-01-04", "Example").statusCode());
        assertFailure(409, "HOLIDAY_ALREADY_EXISTS", addHoliday("2027-01-06", "Epiphany"));
        assertEquals("""
                {"shifts":[{"date":"2027-01-06","type":"GUARD","start":"2027-01-06T08:00:00Z","end":"2027-01-07T08:00:00Z"}]}""", expectedAfterAssigning(HOSPITAL, "2027-01-04", "2027-01-07"));
        assertEquals(204, send("DELETE", "/schedules/holidays/2027-01-04", "").statusCode());
        assertFailure(404, "HOLIDAY_NOT_FOUND", send("DELETE", "/schedules/holidays/2027-01-04", ""));
        assertResponse(200, "{\"holidays\":[{\"date\":\"2027-01-06\",\"name\":\"Epiphany\"}]}", send("GET", "/schedules/holidays", ""));
    }

    @Test
    void aHolidayDoesNotHideAnOverlapBetweenSchedules() throws Exception {
        addHoliday("2027-01-05", "Example");
        String nights = createSchedule("""
                {"name":"Nights","type":"ROTATING","cycleStart":"2027-01-04","cycle":[{"type":"REGULAR","start":"22:00","end":"06:00"}]}""");
        String dawn = createSchedule("""
                {"name":"Dawn","type":"CONTINUOUS","workdays":["TUESDAY"],"slots":[{"start":"05:00","end":"13:00"}]}""");
        assertEquals(201, assign("U101", nights, "2027-01-04", "2027-01-04").statusCode());
        assertFailure(409, "SHIFT_OVERLAP", assign("U101", dawn, "2027-01-05", "2027-01-31"));
    }

    @Test
    void changesTheScheduleOfAnEmployee() throws Exception {
        String office = createSchedule(OFFICE);
        HttpResponse<String> open = assignOpen("U101", office, "2027-01-04");
        assertEquals(201, open.statusCode());
        assertFailure(409, "ASSIGNMENT_OVERLAP", assignOpen("U101", office, "2027-02-01"));
        String end = "/schedules/assignments/" + valueIn(open, "id") + "/end";
        assertFailure(409, "DATE_OUT_OF_ASSIGNMENT", send("PUT", end, "{\"date\":\"2027-01-03\"}"));
        assertEquals("2027-01-31", valueIn(send("PUT", end, "{\"date\":\"2027-01-31\"}"), "to"));
        assertEquals(201, assignOpen("U101", office, "2027-02-01").statusCode());
        assertEquals(2, JsonParser.parseString(send("GET", "/schedules/assignments?employeeId=U101", "").body()).getAsJsonObject().getAsJsonArray("assignments").size());
        assertFailure(404, "ASSIGNMENT_NOT_FOUND", send("PUT", "/schedules/assignments/unknown/end", "{\"date\":\"2027-01-31\"}"));
    }

    @Test
    void rejectsAssignmentsWithoutAValidEmployeeOrSchedule() throws Exception {
        String office = createSchedule(OFFICE);
        assertFailure(404, "EMPLOYEE_NOT_FOUND", assignOpen("U999", office, "2027-01-04"));
        assertFailure(409, "EMPLOYEE_INACTIVE", assignOpen("U102", office, "2027-01-04"));
        assertFailure(404, "SCHEDULE_NOT_FOUND", assignOpen("U101", "unknown", "2027-01-04"));
        assertFailure(400, "INVALID_REQUEST", assign("U101", office, "2027-01-04", "2027-01-03"));
        assertFailure(400, "INVALID_REQUEST", assignOpen("U101", office, "-999999999-01-01"));
        assertResponse(200, "{\"assignments\":[]}", send("GET", "/schedules/assignments?employeeId=U101", ""));
    }

    @Test
    void expectsNoWorkFromTheDeactivationOfAnEmployee() throws Exception {
        app.stop();
        AtomicReference<Optional<Instant>> deactivation = new AtomicReference<>(Optional.empty());
        start(id -> Optional.of(new Employee(id, deactivation.get())));
        String office = createSchedule(OFFICE);
        assignOpen("U101", office, "2027-01-04");
        String assignments = send("GET", "/schedules/assignments?employeeId=U101", "").body();
        deactivation.set(Optional.of(Instant.parse("2027-01-05T12:00:00Z")));
        assertResponse(200, """
                {"shifts":[{"date":"2027-01-04","type":"REGULAR","start":"2027-01-04T08:00:00Z","end":"2027-01-04T16:00:00Z"},{"date":"2027-01-05","type":"REGULAR","start":"2027-01-05T08:00:00Z","end":"2027-01-05T12:00:00Z"}]}""", expected("2027-01-04", "2027-01-31"));
        assertResponse(200, "{\"shifts\":[]}", expected("2027-01-06", "2027-01-31"));
        assertResponse(200, assignments, send("GET", "/schedules/assignments?employeeId=U101", ""));
    }

    @Test
    void reportsUnknownEmployeesWhenConsultingShifts() throws Exception {
        assertFailure(404, "EMPLOYEE_NOT_FOUND", send("GET", "/schedules/expected?employeeId=U999&from=2027-01-04&to=2027-01-04", ""));
    }

    @Test
    void distinguishesTheReasonsForHavingNoExpectedShifts() throws Exception {
        assertFailure(409, "NO_ASSIGNED_SCHEDULE", expected("2027-01-04", "2027-01-04"));
        assign("U101", createSchedule(OFFICE), "2027-01-04", "2027-01-10");
        assertFailure(409, "DATE_OUT_OF_ASSIGNMENT", expected("2027-01-11", "2027-01-12"));
        assertResponse(200, "{\"shifts\":[]}", expected("2027-01-10", "2027-01-12"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?employeeId=U101", "?employeeId=U101&from=2027-01-04", "?employeeId=U101&from=2027-01-04&to=x", "?employeeId=U101&from=2027-01-04&to=2027-01-03", "?employeeId=U101&from=2027-01-04&to=2029-01-04"})
    void rejectsInvalidPeriods(String query) throws Exception {
        assertFailure(400, "INVALID_REQUEST", send("GET", "/schedules/expected" + query, ""));
    }

    @Test
    void rejectsInvalidBodies() throws Exception {
        assertFailure(400, "INVALID_REQUEST", send("POST", "/schedules", "{\"name\":\"Office\"}"));
        assertFailure(400, "INVALID_REQUEST", send("POST", "/schedules", "{"));
        assertFailure(400, "INVALID_REQUEST", send("POST", "/schedules/holidays", "{\"date\":\"2027-02-30\",\"name\":\"X\"}"));
        assertFailure(400, "INVALID_REQUEST", send("POST", "/schedules/holidays", "{\"date\":\"2027-01-06\",\"name\":\" \"}"));
    }

    @Test
    void reportsAnUnavailableEmployeeService() throws Exception {
        app.stop();
        start(id -> {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        });
        assertFailure(503, "SERVICE_UNAVAILABLE", assignOpen("U101", createSchedule(OFFICE), "2027-01-04"));
    }

    private void start(EmployeeService employees) {
        app = new ScheduleService("node-test", ZoneId.of("Atlantic/Canary"), new InMemoryScheduleStore(), new InMemoryAssignmentStore(), new InMemoryHolidayStore(), employees)
                .createApp().start("127.0.0.1", 0);
    }

    private void restart() {
        app.stop();
        start(id -> Optional.of(new Employee(id, Optional.empty())));
    }

    private String expectedAfterAssigning(String schedule, String from, String to) throws Exception {
        assertEquals(201, assignOpen("U101", createSchedule(schedule), "2027-01-04").statusCode());
        return expected(from, to).body();
    }

    private HttpResponse<String> expected(String from, String to) throws Exception {
        return send("GET", "/schedules/expected?employeeId=U101&from=" + from + "&to=" + to, "");
    }

    private String createSchedule(String schedule) throws Exception {
        return valueIn(send("POST", "/schedules", schedule), "id");
    }

    private HttpResponse<String> addHoliday(String date, String name) throws Exception {
        return send("POST", "/schedules/holidays", "{\"date\":\"" + date + "\",\"name\":\"" + name + "\"}");
    }

    private HttpResponse<String> assign(String employee, String schedule, String from, String to) throws Exception {
        return send("POST", "/schedules/assignments", "{\"employeeId\":\"" + employee + "\",\"scheduleId\":\"" + schedule + "\",\"from\":\"" + from + "\",\"to\":\"" + to + "\"}");
    }

    private HttpResponse<String> assignOpen(String employee, String schedule, String from) throws Exception {
        return send("POST", "/schedules/assignments", "{\"employeeId\":\"" + employee + "\",\"scheduleId\":\"" + schedule + "\",\"from\":\"" + from + "\"}");
    }

    private String valueIn(HttpResponse<String> response, String field) {
        return JsonParser.parseString(response.body()).getAsJsonObject().get(field).getAsString();
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertResponse(status, "{\"error\":\"" + error + "\"}", response);
    }

    private void assertResponse(int status, String body, HttpResponse<String> response) {
        assertEquals(body, response.body());
        assertEquals(status, response.statusCode());
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + app.port() + path);
        return client.send(HttpRequest.newBuilder(uri).method(method, HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
