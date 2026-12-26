package software.ulpgc.presence.infrastructure.adapters.out;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;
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

class HttpServicesTest {
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final BuildingId BUILDING = new BuildingId("A20");
    private HttpServer server;
    private HttpClient client;
    private HttpEmployeeService employees;
    private HttpBuildingService buildings;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        client = HttpClient.newHttpClient();
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        employees = new HttpEmployeeService(client, url);
        buildings = new HttpBuildingService(client, url);
    }

    @AfterEach
    void stopServer() {
        client.close();
        server.stop(0);
    }

    @Test
    void obtainsEmployeesWithTheirDeactivation() {
        respond("/employees/U101", 200, "{\"id\":\"U101\",\"active\":true}");
        respond("/employees/U102", 200, "{\"id\":\"U102\",\"active\":false,\"deactivatedAt\":\"2027-01-04T12:00:00Z\"}");
        assertEquals(Optional.of(new Employee(EMPLOYEE, Optional.empty())), employees.find(EMPLOYEE));
        EmployeeId inactive = new EmployeeId("U102");
        assertEquals(Optional.of(new Employee(inactive, Optional.of(Instant.parse("2027-01-04T12:00:00Z")))), employees.find(inactive));
    }

    @Test
    void obtainsActiveAndInactiveBuildings() {
        respond("/buildings/A20", 200, "{\"id\":\"A20\",\"active\":true}");
        respond("/buildings/A21", 200, "{\"id\":\"A21\",\"active\":false}");
        assertEquals(Optional.of(new Building(BUILDING, true)), buildings.find(BUILDING));
        assertEquals(Optional.of(new Building(new BuildingId("A21"), false)), buildings.find(new BuildingId("A21")));
    }

    @ParameterizedTest
    @CsvSource({"404,{}", "200,{\"employees\":[]}"})
    void obtainsNothingWhenTheResponseIsNotTheRequestedItem(int status, String body) {
        respond("/", status, body);
        assertEquals(Optional.empty(), employees.find(EMPLOYEE));
        assertEquals(Optional.empty(), buildings.find(BUILDING));
    }

    @ParameterizedTest
    @CsvSource({"502,{}", "200,<html>"})
    void reportsWrongResponses(int status, String body) {
        respond("/", status, body);
        assertUnavailable();
    }

    @Test
    void reportsAStoppedService() {
        server.stop(0);
        assertUnavailable();
    }

    private void assertUnavailable() {
        assertEquals(Failure.SERVICE_UNAVAILABLE, assertThrows(OperationException.class, () -> employees.find(EMPLOYEE)).failure());
        assertEquals(Failure.SERVICE_UNAVAILABLE, assertThrows(OperationException.class, () -> buildings.find(BUILDING)).failure());
    }

    private void respond(String path, int status, String body) {
        server.createContext(path, exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
