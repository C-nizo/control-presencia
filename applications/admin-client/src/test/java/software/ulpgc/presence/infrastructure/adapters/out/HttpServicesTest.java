package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.*;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class HttpServicesTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 4);
    private HttpClient client;
    private JsonHttpClient json;
    private HttpServer server;
    private int status = 200;
    private String response = "";
    private String request;
    private String requestBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            request = exchange.getRequestMethod() + " " + exchange.getRequestURI();
            requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = HttpClient.newHttpClient();
        json = new JsonHttpClient(client, "http://127.0.0.1:" + server.getAddress().getPort() + "/api", Duration.ofSeconds(40));
    }

    @AfterEach
    void stopServer() {
        client.shutdownNow();
        server.stop(0);
    }

    @ParameterizedTest
    @CsvSource({"employees", "buildings"})
    void managesDirectories(String name) {
        HttpDirectory directory = name.equals("employees") ? HttpDirectory.ofEmployees(json) : HttpDirectory.ofBuildings(json);
        response = "{\"" + name + "\":[{\"id\":\"X1\",\"name\":\"First\",\"active\":true},{\"id\":\"X2\",\"name\":\"Second\",\"active\":false}]}";
        assertEquals(List.of(new DirectoryEntry("X1", "First", true), new DirectoryEntry("X2", "Second", false)), directory.findAll().join());
        assertEquals("GET /api/" + name, request);
        response = "{\"id\":\"X3\",\"name\":\"Third\",\"active\":true}";
        directory.add("X3", "Third").join();
        assertRequest("POST /api/" + name, "{\"id\":\"X3\",\"name\":\"Third\"}");
        status = 204;
        response = "";
        directory.deactivate("X3").join();
        assertEquals("DELETE /api/" + name + "/X3", request);
    }

    @ParameterizedTest
    @MethodSource("schedules")
    void sendsAndReadsEveryTypeOfSchedule(Schedule schedule, String body) {
        HttpScheduleService service = new HttpScheduleService(json);
        response = "{}";
        service.add(schedule).join();
        assertRequest("POST /api/schedules", "{" + body + "}");
        response = "{\"schedules\":[{\"id\":\"s1\"," + body + "}]}";
        assertEquals(List.of(new SavedSchedule("s1", schedule)), service.findAll().join());
    }

    @Test
    void managesAssignments() {
        HttpAssignmentService service = new HttpAssignmentService(json);
        response = "{\"assignments\":[{\"id\":\"a1\",\"employeeId\":\"U101\",\"scheduleId\":\"s1\",\"from\":\"2027-01-04\"}]}";
        assertEquals(List.of(new Assignment("a1", "s1", new Period(DAY, Optional.empty()))), service.findOf("U101").join());
        assertEquals("GET /api/schedules/assignments?employeeId=U101", request);
        response = "{\"id\":\"a1\",\"from\":\"2027-01-04\"}";
        service.assign("U101", "s1", new Period(DAY, Optional.empty())).join();
        assertRequest("POST /api/schedules/assignments", "{\"employeeId\":\"U101\",\"scheduleId\":\"s1\",\"from\":\"2027-01-04\"}");
        service.assign("U101", "s1", new Period(DAY, Optional.of(DAY.plusDays(6)))).join();
        assertRequest("POST /api/schedules/assignments", "{\"employeeId\":\"U101\",\"scheduleId\":\"s1\",\"from\":\"2027-01-04\",\"to\":\"2027-01-10\"}");
        service.end("a1", DAY).join();
        assertRequest("PUT /api/schedules/assignments/a1/end", "{\"date\":\"2027-01-04\"}");
    }

    @Test
    void managesHolidays() {
        HttpHolidayService service = new HttpHolidayService(json);
        Holiday holiday = new Holiday(LocalDate.of(2027, 1, 6), "Epifanía");
        response = "{\"holidays\":[{\"date\":\"2027-01-06\",\"name\":\"Epifanía\"}]}";
        assertEquals(List.of(holiday), service.findAll().join());
        response = "{}";
        service.add(holiday).join();
        assertRequest("POST /api/schedules/holidays", "{\"date\":\"2027-01-06\",\"name\":\"Epifanía\"}");
        status = 204;
        response = "";
        service.remove(holiday).join();
        assertEquals("DELETE /api/schedules/holidays/2027-01-06", request);
    }

    @Test
    void recordsManualClockingsAndReadsTheHistoryInOrder() {
        HttpTrackingService service = new HttpTrackingService(json);
        Clocking entry = Clocking.manual("A20", Instant.parse("2027-01-04T08:00:00Z"), Clocking.Type.IN);
        Clocking exit = new Clocking("A20", Instant.parse("2027-01-04T16:00:00Z"), Clocking.Type.OUT, Clocking.Origin.DEVICE);
        String first = "{\"sequence\":1,\"buildingId\":\"A20\",\"ts\":\"2027-01-04T08:00:00Z\",\"type\":\"IN\",\"origin\":\"MANUAL\"}";
        String second = "{\"sequence\":2,\"buildingId\":\"A20\",\"ts\":\"2027-01-04T16:00:00Z\",\"type\":\"OUT\",\"origin\":\"DEVICE\"}";
        response = first;
        assertEquals(new TrackingEvent(1, entry), service.record("U101", entry).join());
        assertRequest("POST /api/tracking/events/manual", "{\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"ts\":\"2027-01-04T08:00:00Z\",\"type\":\"IN\"}");
        response = "{\"events\":[" + second + "," + first + "]}";
        assertEquals(new EmployeeTrack("U101", List.of(new TrackingEvent(1, entry), new TrackingEvent(2, exit))), service.findTrack("U101").join());
        assertEquals("GET /api/tracking/employees/U101/events", request);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "409|{\"error\":\"SHIFT_OVERLAP\"}|SHIFT_OVERLAP|false",
            "500|{\"error\":\"INTERNAL_ERROR\"}|UNEXPECTED|true",
            "502|<html>Bad Gateway</html>|NO_RESPONSE|true"
    })
    void distinguishesRejectionsFromDoubtfulResults(int code, String body, Failure expected, boolean doubt) {
        status = code;
        response = body;
        CompletionException error = assertThrows(CompletionException.class, () -> new HttpScheduleService(json).findAll().join());
        assertEquals(expected, ServiceException.failureOf(error));
        assertEquals(doubt, ServiceException.failureOf(error).leavesDoubt());
    }

    private static Stream<Arguments> schedules() {
        List<DayOfWeek> days = List.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
        return Stream.of(
                Arguments.of(new Schedule("Office", false, new SchedulePlan.Continuous(days, slot(8, 16))),
                        "\"name\":\"Office\",\"type\":\"CONTINUOUS\",\"worksOnHolidays\":false,\"workdays\":[\"MONDAY\",\"FRIDAY\"],\"slots\":[{\"start\":\"08:00\",\"end\":\"16:00\"}]"),
                Arguments.of(new Schedule("Shop", false, new SchedulePlan.Split(days, List.of(slot(9, 13), slot(16, 20)))),
                        "\"name\":\"Shop\",\"type\":\"SPLIT\",\"worksOnHolidays\":false,\"workdays\":[\"MONDAY\",\"FRIDAY\"],\"slots\":[{\"start\":\"09:00\",\"end\":\"13:00\"},{\"start\":\"16:00\",\"end\":\"20:00\"}]"),
                Arguments.of(new Schedule("Hospital", true, new SchedulePlan.Rotating(DAY, List.of(new CycleDay(CycleDay.Type.GUARD, Optional.of(slot(8, 8))), CycleDay.rest()))),
                        "\"name\":\"Hospital\",\"type\":\"ROTATING\",\"worksOnHolidays\":true,\"cycleStart\":\"2027-01-04\",\"cycle\":[{\"type\":\"GUARD\",\"start\":\"08:00\",\"end\":\"08:00\"},{\"type\":\"REST\"}]")
        );
    }

    private static TimeSlot slot(int start, int end) {
        return new TimeSlot(LocalTime.of(start, 0), LocalTime.of(end, 0));
    }

    private void assertRequest(String line, String body) {
        assertEquals(line, request);
        assertEquals(JsonParser.parseString(body), JsonParser.parseString(requestBody));
    }
}
