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
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryJustificationStore;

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
    private static final String JANUARY_4 = "?from=2027-01-04&to=2027-01-04";
    private static final String LATE = "{\"type\":\"LATE_ARRIVAL\",\"date\":\"2027-01-04\",\"start\":\"2027-01-04T08:00:00Z\",\"duration\":\"PT20M\"";
    private static final String JUSTIFIED_LATE = LATE + ",\"justified\":true,\"justification\":{\"reason\":\"Medical appointment\",\"ts\":\"2027-01-07T12:00:00Z\"}}";
    private final InMemoryEventStore events = new InMemoryEventStore();
    private final InMemoryJustificationStore justifications = new InMemoryJustificationStore();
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
                {"date":"2027-01-04","finished":true,"expected":"PT8H","worked":"PT7H40M","deviation":"PT-20M","incidents":[{"type":"LATE_ARRIVAL","date":"2027-01-04","start":"2027-01-04T08:00:00Z","duration":"PT20M","justified":false}]},\
                {"date":"2027-01-05","finished":true,"expected":"PT8H","worked":"PT0S","deviation":"PT-8H","incidents":[{"type":"ABSENCE","date":"2027-01-05","start":"2027-01-05T08:00:00Z","duration":"PT8H","justified":false}]}]}""", get("/presence/U101/summary?from=2027-01-04&to=2027-01-05"));
    }

    @Test
    void filtersIncidentsByType() throws Exception {
        record(1, "2027-01-04T08:20", TrackingEvent.Type.IN);
        record(2, "2027-01-04T16:00", TrackingEvent.Type.OUT);
        String absence = "{\"type\":\"ABSENCE\",\"date\":\"2027-01-05\",\"start\":\"2027-01-05T08:00:00Z\",\"duration\":\"PT8H\",\"justified\":false}";
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + absence + "]}", get("/presence/U101/incidents?from=2027-01-04&to=2027-01-05&type=ABSENCE"));
        assertResponse(200, "{\"complete\":true,\"incidents\":[]}", get("/presence/U101/incidents?from=2027-01-04&to=2027-01-05&type=MISSING_CLOCK_OUT"));
        assertFailure(400, "INVALID_REQUEST", get("/presence/U101/incidents?from=2027-01-04&to=2027-01-05&type=OTHER"));
    }

    @Test
    void justifiesAnIncidentWithoutChangingEventsOrHours() throws Exception {
        recordLateArrival();
        String eventsBefore = get("/presence/U101/events" + JANUARY_4).body();
        assertResponse(200, dayWith(LATE + ",\"justified\":false}"), get("/presence/U101/summary" + JANUARY_4));
        assertResponse(201, JUSTIFIED_LATE, justify(LATE + ",\"reason\":\" Medical appointment \"}"));
        assertResponse(200, dayWith(JUSTIFIED_LATE), get("/presence/U101/summary" + JANUARY_4));
        assertEquals(eventsBefore, get("/presence/U101/events" + JANUARY_4).body());
    }

    @Test
    void separatesJustifiedIncidentsFromTheOthers() throws Exception {
        recordLateArrival();
        justify(LATE + ",\"reason\":\"Medical appointment\"}");
        String query = "/presence/U101/incidents?from=2027-01-04&to=2027-01-05";
        String absence = "{\"type\":\"ABSENCE\",\"date\":\"2027-01-05\",\"start\":\"2027-01-05T08:00:00Z\",\"duration\":\"PT8H\",\"justified\":false}";
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + JUSTIFIED_LATE + "," + absence + "]}", get(query));
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + JUSTIFIED_LATE + "]}", get(query + "&justified=true"));
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + absence + "]}", get(query + "&justified=false"));
        assertResponse(200, "{\"complete\":true,\"incidents\":[]}", get(query + "&justified=true&type=ABSENCE"));
        assertFailure(400, "INVALID_REQUEST", get(query + "&justified=yes"));
    }

    @Test
    void keepsTheOriginalReason() throws Exception {
        recordLateArrival();
        justify(LATE + ",\"reason\":\"Medical appointment\"}");
        assertFailure(409, "INCIDENT_ALREADY_JUSTIFIED", justify(LATE + ",\"reason\":\"Another reason\"}"));
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + JUSTIFIED_LATE + "]}", get("/presence/U101/incidents" + JANUARY_4));
    }

    @Test
    void justifiesOnlyIncidentsThatExist() throws Exception {
        record(1, "2027-01-04T08:00", TrackingEvent.Type.IN);
        record(2, "2027-01-04T16:00", TrackingEvent.Type.OUT);
        assertFailure(404, "INCIDENT_NOT_FOUND", justify(LATE + ",\"reason\":\"Medical appointment\"}"));
        assertFailure(409, "DATE_OUT_OF_ASSIGNMENT", justify(LATE.replace("2027-01-04", "2027-02-04") + ",\"reason\":\"Medical appointment\"}"));
    }

    @Test
    void aJustifiedAbsenceDoesNotCoverTheDelayDiscoveredLater() throws Exception {
        String absence = "{\"type\":\"ABSENCE\",\"date\":\"2027-01-04\",\"start\":\"2027-01-04T08:00:00Z\",\"duration\":\"PT8H\"";
        assertEquals(201, justify(absence + ",\"reason\":\"Illness\"}").statusCode());
        recordLateArrival();
        assertResponse(200, "{\"complete\":true,\"incidents\":[" + LATE + ",\"justified\":false}]}", get("/presence/U101/incidents" + JANUARY_4));
        assertEquals(1, justifications.findOf(EMPLOYEE).all().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"}", ",\"reason\":\"  \"}", ",\"reason\":null}", ",\"reason\":\"x\",\"type\":\"OTHER\"}", ",\"reason\":\"x\",\"date\":\"+999999999-12-31\"}", ",\"reason\":\"x\",\"duration\":\"long\"}", ""})
    void rejectsInvalidJustifications(String ending) throws Exception {
        recordLateArrival();
        assertFailure(400, "INVALID_REQUEST", justify(LATE + ending));
        assertFailure(400, "INVALID_REQUEST", justify(LATE + ",\"reason\":\"" + "x".repeat(201) + "\"}"));
        assertEquals(0, justifications.findOf(EMPLOYEE).all().size());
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

    private void recordLateArrival() {
        record(1, "2027-01-04T08:20", TrackingEvent.Type.IN);
        record(2, "2027-01-04T16:00", TrackingEvent.Type.OUT);
    }

    private String dayWith(String incident) {
        String hours = "\"expected\":\"PT8H\",\"worked\":\"PT7H40M\",\"deviation\":\"PT-20M\"";
        return "{\"complete\":true," + hours + ",\"days\":[{\"date\":\"2027-01-04\",\"finished\":true," + hours + ",\"incidents\":[" + incident + "]}]}";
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

    @Test
    void doesNotBlameTheRequestForAnInternalFailureWhileJustifying() throws Exception {
        start((employee, period) -> {
            throw new IllegalArgumentException("Invalid shift");
        }, "2027-01-04T18:00");
        assertFailure(500, "INTERNAL_ERROR", justify(LATE + ",\"reason\":\"Medical appointment\"}"));
    }

    private void start(ScheduleService schedules, String now) {
        Clock clock = Clock.fixed(at(now), ZoneOffset.UTC);
        PresenceEvaluator evaluator = new PresenceEvaluator(schedules, ZoneId.of("Atlantic/Canary"), Duration.ofMinutes(5), clock);
        app = new PresenceService("node-test", events, justifications, evaluator, clock).createApp().start("127.0.0.1", 0);
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertResponse(status, "{\"error\":\"" + error + "\"}", response);
    }

    private void assertResponse(int status, String body, HttpResponse<String> response) {
        assertEquals(body, response.body());
        assertEquals(status, response.statusCode());
    }

    private HttpResponse<String> justify(String incident) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + app.port() + "/presence/U101/justifications");
        return client.send(HttpRequest.newBuilder(uri).POST(HttpRequest.BodyPublishers.ofString(incident)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + app.port() + path);
        return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }
}
