package software.ulpgc.presence.infrastructure.adapters.out;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.EmployeeId;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static software.ulpgc.presence.architecture.Attendance.period;
import static software.ulpgc.presence.architecture.Attendance.shift;

class HttpScheduleServiceTest {
    private HttpServer server;
    private HttpClient client;
    private HttpScheduleService schedules;
    private String requestedUri;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        client = HttpClient.newHttpClient();
        schedules = new HttpScheduleService(client, "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stopServer() {
        client.close();
        server.stop(0);
    }

    @Test
    void obtainsTheShiftsOfThePeriod() {
        respond(200, "{\"shifts\":[{\"date\":\"2027-01-04\",\"type\":\"REGULAR\",\"start\":\"2027-01-04T08:00:00Z\",\"end\":\"2027-01-04T16:00:00Z\"}]}");
        assertEquals(List.of(shift("2027-01-04T08:00", "2027-01-04T16:00")), schedules.findShifts(new EmployeeId("U 101"), period("2027-01-03", "2027-01-05")));
        assertEquals("/schedules/expected?employeeId=U+101&from=2027-01-03&to=2027-01-05", requestedUri);
    }

    @ParameterizedTest
    @CsvSource({
            "400,INVALID_REQUEST,INVALID_REQUEST",
            "404,EMPLOYEE_NOT_FOUND,EMPLOYEE_NOT_FOUND",
            "409,NO_ASSIGNED_SCHEDULE,NO_ASSIGNED_SCHEDULE",
            "409,DATE_OUT_OF_ASSIGNMENT,DATE_OUT_OF_ASSIGNMENT",
            "409,UNKNOWN,SERVICE_UNAVAILABLE",
            "503,SERVICE_UNAVAILABLE,SERVICE_UNAVAILABLE"
    })
    void keepsTheReasonOfEachFailure(int status, String error, Failure expected) {
        respond(status, "{\"error\":\"" + error + "\"}");
        assertFailure(expected);
    }

    @Test
    void reportsWrongResponsesAndStoppedServices() {
        respond(200, "<html>");
        assertFailure(Failure.SERVICE_UNAVAILABLE);
        server.stop(0);
        assertFailure(Failure.SERVICE_UNAVAILABLE);
    }

    private void assertFailure(Failure failure) {
        assertEquals(failure, assertThrows(OperationException.class, () -> schedules.findShifts(new EmployeeId("U101"), period("2027-01-04", "2027-01-04"))).failure());
    }

    private void respond(int status, String body) {
        server.createContext("/", exchange -> {
            requestedUri = exchange.getRequestURI().toString();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
