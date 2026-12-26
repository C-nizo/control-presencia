package software.ulpgc.presence.infrastructure.adapters.out;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HttpEmployeeServiceTest {
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private HttpServer server;
    private HttpClient client;
    private HttpEmployeeService employees;
    private String requestedPath;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        client = HttpClient.newHttpClient();
        employees = new HttpEmployeeService(client, "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stopServer() {
        client.close();
        server.stop(0);
    }

    @Test
    void distinguishesActiveAndInactiveEmployees() {
        respond(200, "{\"id\":\"U101\",\"active\":true}");
        assertEquals(Optional.of(new Employee(EMPLOYEE, Optional.empty())), employees.find(EMPLOYEE));
        assertEquals("/employees/U101", requestedPath);
        server.removeContext("/");
        respond(200, "{\"id\":\"U101\",\"active\":false,\"deactivatedAt\":\"2027-01-04T12:00:00Z\"}");
        assertEquals(Optional.of(new Employee(EMPLOYEE, Optional.of(Instant.parse("2027-01-04T12:00:00Z")))), employees.find(EMPLOYEE));
    }

    @Test
    void obtainsNoEmployeeWhenItIsUnknown() {
        respond(404, "{}");
        assertEquals(Optional.empty(), employees.find(new EmployeeId("a/b c")));
        assertEquals("/employees/a%2Fb+c", requestedPath);
    }

    @Test
    void obtainsNoEmployeeWhenAnEmptyIdReturnsTheWholeList() {
        respond(200, "{\"employees\":[]}");
        assertEquals(Optional.empty(), employees.find(new EmployeeId("")));
    }

    @ParameterizedTest
    @CsvSource({"502,{}", "200,<html>"})
    void reportsWrongResponses(int status, String body) {
        respond(status, body);
        assertUnavailable();
    }

    @Test
    void reportsAStoppedService() {
        server.stop(0);
        assertUnavailable();
    }

    private void assertUnavailable() {
        assertEquals(Failure.SERVICE_UNAVAILABLE, assertThrows(OperationException.class, () -> employees.find(EMPLOYEE)).failure());
    }

    private void respond(int status, String body) {
        server.createContext("/", exchange -> {
            requestedPath = exchange.getRequestURI().getRawPath();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
