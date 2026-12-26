package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryEventStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static software.ulpgc.presence.architecture.Attendance.at;
import static software.ulpgc.presence.architecture.Attendance.period;
import static software.ulpgc.presence.architecture.Attendance.shift;

class PresenceServiceTest {
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final Period ASSIGNMENT = period("2027-01-04", "2027-01-07");
    private final InMemoryEventStore events = new InMemoryEventStore();
    private List<ExpectedShift> shifts = List.of(
            shift("2027-01-04T08:00", "2027-01-04T16:00"),
            shift("2027-01-05T08:00", "2027-01-05T16:00"),
            shift("2027-01-06T22:00", "2027-01-07T06:00")
    );
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        startAt("2027-01-07T12:00");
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
    void summarizesHoursDeviationAndIncidents() throws Exception {
        record(1, "2027-01-04T08:20", TrackingEvent.Type.IN);
        record(2, "2027-01-04T16:00", TrackingEvent.Type.OUT);
        assertResponse(200, """
                {"complete":true,"expected":"PT16H","worked":"PT7H40M","deviation":"PT-8H-20M","days":[\
                {"date":"2027-01-04","finished":true,"expected":"PT8H","worked":"PT7H40M","deviation":"PT-20M","incidents":[{"type":"LATE_ARRIVAL","date":"2027-01-04","start":"2027-01-04T08:00:00Z","duration":"PT20M"}]},\
                {"date":"2027-01-05","finished":true,"expected":"PT8H","worked":"PT0S","deviation":"PT-8H","incidents":[{"type":"ABSENCE","date":"2027-01-05","start":"2027-01-05T08:00:00Z","duration":"PT8H"}]}]}""", get("/presence/U101/summary?from=2027-01-04&to=2027-01-05"));
    }

    @Test
    void filtersIncidentsByType() throws Exception {
        record(1, "2027-01-04T08:20", TrackingEvent.Type.IN);
        record(2, "2027-01-04T16:00", TrackingEvent.Type.OUT);
        String absence = "{\"type\":\"ABSENCE\",\"date\":\"2027-01-05\",\"start\":\"2027-01-05T08:00:00Z\",\"duration\":\"PT8H\"}";
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + absence + "]}", get("/presence/U101/incidents?from=2027-01-04&to=2027-01-05&type=ABSENCE"));
        assertResponse(200, "{\"complete\":true,\"incidents\":[]}", get("/presence/U101/incidents?from=2027-01-04&to=2027-01-05&type=MISSING_CLOCK_OUT"));
        assertFailure(400, "INVALID_REQUEST", get("/presence/U101/incidents?from=2027-01-04&to=2027-01-05&type=OTHER"));
    }

    @Test
    void attributesANightToTheDayItStartsEvenIfOnlyTheNextDayIsRequested() throws Exception {
        record(1, "2027-01-06T22:00", TrackingEvent.Type.IN);
        record(2, "2027-01-07T06:00", TrackingEvent.Type.OUT);
        assertResponse(200, "{\"complete\":true,\"expected\":\"PT0S\",\"worked\":\"PT0S\",\"deviation\":\"PT0S\",\"days\":[]}", get("/presence/U101/summary?from=2027-01-07&to=2027-01-07"));
        assertResponse(200, "{\"complete\":true,\"expected\":\"PT8H\",\"worked\":\"PT8H\",\"deviation\":\"PT0S\",\"days\":[{\"date\":\"2027-01-06\",\"finished\":true,\"expected\":\"PT8H\",\"worked\":\"PT8H\",\"deviation\":\"PT0S\",\"incidents\":[]}]}", get("/presence/U101/summary?from=2027-01-06&to=2027-01-06"));
    }

    @ParameterizedTest
    @CsvSource({"2027-01-03,2027-01-03", "2027-01-08,2027-01-08", "2026-12-01,2027-01-03", "2027-01-08,2027-02-28"})
    void rejectsPeriodsNextToTheAssignment(String from, String to) throws Exception {
        for (String resource : List.of("summary", "incidents")) {
            assertFailure(409, "DATE_OUT_OF_ASSIGNMENT", get("/presence/U101/" + resource + "?from=" + from + "&to=" + to));
        }
    }

    @ParameterizedTest
    @CsvSource({"2027-01-01,2027-01-04", "2027-01-07,2027-01-31", "2027-01-07,2027-01-07"})
    void acceptsPeriodsThatShareADayWithTheAssignment(String from, String to) throws Exception {
        assertEquals(200, get("/presence/U101/summary?from=" + from + "&to=" + to).statusCode());
    }

    @Test
    void theLastNightOfAnAssignmentBelongsToItsStartDate() throws Exception {
        shifts = List.of(shift("2027-01-07T22:00", "2027-01-08T06:00"));
        record(1, "2027-01-07T22:00", TrackingEvent.Type.IN);
        restartAt("2027-01-08T03:00");
        assertResponse(200, "{\"complete\":true,\"status\":\"PRESENT\"}", get("/presence/U101/status"));
        record(2, "2027-01-08T06:00", TrackingEvent.Type.OUT);
        restartAt("2027-01-08T07:00");
        assertResponse(200, "{\"complete\":true,\"expected\":\"PT8H\",\"worked\":\"PT8H\",\"deviation\":\"PT0S\",\"days\":[{\"date\":\"2027-01-07\",\"finished\":true,\"expected\":\"PT8H\",\"worked\":\"PT8H\",\"deviation\":\"PT0S\",\"incidents\":[]}]}", get("/presence/U101/summary?from=2027-01-07&to=2027-01-07"));
        assertFailure(409, "DATE_OUT_OF_ASSIGNMENT", get("/presence/U101/summary?from=2027-01-08&to=2027-01-08"));
        assertFailure(409, "DATE_OUT_OF_ASSIGNMENT", get("/presence/U101/status"));
    }

    @Test
    void theLastNightCanBeLateAfterMidnight() throws Exception {
        shifts = List.of(shift("2027-01-07T22:00", "2027-01-08T06:00"));
        restartAt("2027-01-08T03:00");
        assertResponse(200, "{\"complete\":true,\"status\":\"LATE\"}", get("/presence/U101/status"));
    }

    @Test
    void anExitPendingSinceTheLastNightIsRemembered() throws Exception {
        shifts = List.of(shift("2027-01-07T22:00", "2027-01-08T06:00"));
        record(1, "2027-01-08T00:30", TrackingEvent.Type.IN);
        restartAt("2027-01-08T12:00");
        assertResponse(200, "{\"complete\":true,\"status\":\"PENDING_CLOCK_OUT\"}", get("/presence/U101/status"));
    }

    @Test
    void listsTheEventsOfAPeriodAndWarnsAboutMissingOnes() throws Exception {
        record(1, "2027-01-04T08:00", TrackingEvent.Type.IN);
        record(3, "2027-01-05T08:00", TrackingEvent.Type.IN);
        assertResponse(200, "{\"complete\":false,\"events\":[{\"id\":\"event-3\",\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"sequence\":3,\"ts\":\"2027-01-05T08:00:00Z\",\"type\":\"IN\",\"origin\":\"DEVICE\"}]}", get("/presence/U101/events?from=2027-01-05&to=2027-01-05"));
    }

    @Test
    void distinguishesTheCurrentStatusFromPastIncidents() throws Exception {
        assertResponse(200, "{\"complete\":true,\"status\":\"OFF_DUTY\"}", get("/presence/U101/status"));
        restartAt("2027-01-05T09:00");
        assertResponse(200, "{\"complete\":true,\"status\":\"LATE\"}", get("/presence/U101/status"));
        record(1, "2027-01-05T09:00", TrackingEvent.Type.IN);
        restartAt("2027-01-05T09:01");
        assertResponse(200, "{\"complete\":true,\"status\":\"PRESENT\"}", get("/presence/U101/status"));
    }

    @Test
    void remembersAnExitThatHasBeenPendingForDays() throws Exception {
        record(1, "2027-01-04T08:00", TrackingEvent.Type.IN);
        restartAt("2027-03-01T12:00");
        assertResponse(200, "{\"complete\":true,\"status\":\"PENDING_CLOCK_OUT\"}", get("/presence/U101/status"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?from=2027-01-04", "?from=2027-01-04&to=x", "?from=2027-01-05&to=2027-01-04", "?from=2027-01-04&to=2027-02-30", "?from=-999999999-01-01&to=2027-01-04"})
    void rejectsInvalidPeriods(String query) throws Exception {
        for (String resource : List.of("summary", "incidents", "events")) assertFailure(400, "INVALID_REQUEST", get("/presence/U101/" + resource + query));
    }

    @Test
    void reportsTheReasonWhenShiftsCannotBeObtained() throws Exception {
        for (Failure failure : List.of(Failure.EMPLOYEE_NOT_FOUND, Failure.NO_ASSIGNED_SCHEDULE, Failure.DATE_OUT_OF_ASSIGNMENT, Failure.SERVICE_UNAVAILABLE)) {
            app.stop();
            start((employee, period) -> {
                throw new OperationException(failure);
            }, "2027-01-07T12:00");
            HttpResponse<String> response = get("/presence/U101/summary?from=2027-01-04&to=2027-01-05");
            assertEquals("{\"error\":\"" + failure + "\"}", response.body());
            assertEquals(response.body(), get("/presence/U101/status").body());
        }
    }

    private void record(int sequence, String ts, TrackingEvent.Type type) {
        events.add(new TrackingEvent(new TrackingEventId("event-" + sequence), EMPLOYEE, new BuildingId("A20"), sequence, at(ts), type, TrackingEvent.Origin.DEVICE));
    }

    private void restartAt(String now) {
        app.stop();
        startAt(now);
    }

    private void startAt(String now) {
        start(this::assignedShifts, now);
    }

    private List<ExpectedShift> assignedShifts(EmployeeId employee, Period period) {
        if (period.end().isBefore(ASSIGNMENT.start()) || period.start().isAfter(ASSIGNMENT.end())) throw new OperationException(Failure.DATE_OUT_OF_ASSIGNMENT);
        return shifts.stream().filter(shift -> period.contains(shift.date())).toList();
    }

    private void start(ScheduleService schedules, String now) {
        PresenceEvaluator evaluator = new PresenceEvaluator(schedules, ZoneId.of("Atlantic/Canary"), Duration.ofMinutes(5), Clock.fixed(at(now), ZoneOffset.UTC));
        app = new PresenceService("node-test", events, evaluator).createApp().start("127.0.0.1", 0);
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertResponse(status, "{\"error\":\"" + error + "\"}", response);
    }

    private void assertResponse(int status, String body, HttpResponse<String> response) {
        assertEquals(body, response.body());
        assertEquals(status, response.statusCode());
    }

    private HttpResponse<String> get(String path) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + app.port() + path);
        return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }
}
