package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryEmployeeStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmployeeServiceTest {
    private static final String ADA = "{\"id\":\"U101\",\"name\":\"Ada Example\"}";
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        app = new EmployeeService("node-test", new InMemoryEmployeeStore(), Clock.fixed(Instant.parse("2027-01-04T12:00:00Z"), ZoneOffset.UTC)).createApp().start("127.0.0.1", 0);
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
    void registersAndRetrievesEmployees() throws Exception {
        String expected = "{\"id\":\"U101\",\"name\":\"Ada Example\",\"active\":true}";
        assertResponse(201, expected, send("POST", "/employees", ADA));
        assertResponse(200, expected, send("GET", "/employees/U101", ""));
        assertResponse(200, "{\"employees\":[" + expected + "]}", send("GET", "/employees", ""));
    }

    @Test
    void deactivatedEmployeesRemainConsultable() throws Exception {
        send("POST", "/employees", ADA);
        assertResponse(204, "", send("DELETE", "/employees/U101", ""));
        assertResponse(200, "{\"id\":\"U101\",\"name\":\"Ada Example\",\"active\":false,\"deactivatedAt\":\"2027-01-04T12:00:00Z\"}", send("GET", "/employees/U101", ""));
        assertResponse(409, "{\"error\":\"EMPLOYEE_ALREADY_EXISTS\"}", send("POST", "/employees", ADA));
    }

    @Test
    void reportsUnknownEmployees() throws Exception {
        String expected = "{\"error\":\"EMPLOYEE_NOT_FOUND\"}";
        assertResponse(404, expected, send("GET", "/employees/U999", ""));
        assertResponse(404, expected, send("GET", "/employees/not-valid", ""));
        assertResponse(404, expected, send("DELETE", "/employees/U999", ""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "{\"id\":\"U101\"}", "{\"name\":\"Ada\"}", "{\"id\":\"u1\",\"name\":\"Ada\"}", "{\"id\":\"U101\",\"name\":\" \"}", "{\"id\":\"U101\",\"name\":{}}"})
    void rejectsInvalidRequests(String body) throws Exception {
        assertResponse(400, "{\"error\":\"INVALID_REQUEST\"}", send("POST", "/employees", body));
        assertResponse(200, "{\"employees\":[]}", send("GET", "/employees", ""));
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
