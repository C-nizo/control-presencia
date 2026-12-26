package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.*;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class HttpServicesTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 4);
    private static final Instant START = Instant.parse("2027-01-04T08:00:00Z");
    private static final String LATE = "{\"type\":\"LATE_ARRIVAL\",\"date\":\"2027-01-04\",\"start\":\"2027-01-04T08:00:00Z\",\"duration\":\"PT20M\"";
    private static final String JUSTIFIED = LATE + ",\"justified\":true,\"justification\":{\"reason\":\"Médico\",\"ts\":\"2027-01-07T12:00:00Z\"}}";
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

    @Test
    void readsEmployees() {
        response = "{\"employees\":[{\"id\":\"U101\",\"name\":\"Ada Example\",\"active\":true}]}";
        assertEquals(List.of(new Employee("U101", "Ada Example")), new HttpEmployeeService(json).findAll().join());
        assertEquals("GET /api/employees", request);
    }

    @Test
    void readsStatus() {
        response = "{\"complete\":false,\"status\":\"LATE\"}";
        assertEquals(new Answer<>(PresenceStatus.LATE, false), service().findStatus("U101").join());
        assertEquals("GET /api/presence/U101/status", request);
    }

    @Test
    void readsReports() {
        String hours = "\"expected\":\"PT8H\",\"worked\":\"PT7H40M\",\"deviation\":\"PT-20M\"";
        response = "{\"complete\":true," + hours + ",\"days\":[{\"date\":\"2027-01-04\",\"finished\":true," + hours + ",\"incidents\":[" + LATE + ",\"justified\":false}]}]}";
        Hours expected = new Hours(Duration.ofHours(8), Duration.ofMinutes(460), Duration.ofMinutes(-20));
        PresenceReport report = new PresenceReport(expected, List.of(new DayReport(DAY, true, expected, List.of(late(Optional.empty())))));
        assertEquals(new Answer<>(report, true), service().findReport("U101", Period.of(DAY)).join());
        assertEquals("GET /api/presence/U101/summary?from=2027-01-04&to=2027-01-04", request);
    }

    @Test
    void readsJustifiedAndPendingIncidents() {
        response = "{\"complete\":true,\"incidents\":[" + JUSTIFIED + "," + LATE + ",\"justified\":false}]}";
        Justification justification = new Justification("Médico", Instant.parse("2027-01-07T12:00:00Z"));
        List<Incident> incidents = List.of(late(Optional.of(justification)), late(Optional.empty()));
        assertEquals(new Answer<>(incidents, true), service().findIncidents("U101", Period.of(DAY), new IncidentFilter(Optional.empty(), Optional.empty())).join());
        assertEquals("GET /api/presence/U101/incidents?from=2027-01-04&to=2027-01-04", request);
        service().findIncidents("U101", Period.of(DAY), new IncidentFilter(Optional.of(Incident.Type.ABSENCE), Optional.of(false))).join();
        assertEquals("GET /api/presence/U101/incidents?from=2027-01-04&to=2027-01-04&type=ABSENCE&justified=false", request);
    }

    @Test
    void readsEvents() {
        response = "{\"complete\":true,\"events\":[{\"id\":\"e1\",\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"sequence\":1,\"ts\":\"2027-01-04T08:00:00Z\",\"type\":\"IN\",\"origin\":\"DEVICE\"}]}";
        TrackingEvent event = new TrackingEvent(START, TrackingEvent.Type.IN, "A20", TrackingEvent.Origin.DEVICE);
        assertEquals(new Answer<>(List.of(event), true), service().findEvents("U101", Period.of(DAY)).join());
        assertEquals("GET /api/presence/U101/events?from=2027-01-04&to=2027-01-04", request);
    }

    @Test
    void sendsJustifications() {
        status = 201;
        response = JUSTIFIED;
        service().justify("U101", late(Optional.empty()), "Médico").join();
        assertEquals("POST /api/presence/U101/justifications", request);
        assertEquals(JsonParser.parseString(LATE + ",\"reason\":\"Médico\"}"), JsonParser.parseString(requestBody));
    }

    @ParameterizedTest
    @CsvSource({"404,INCIDENT_NOT_FOUND,INCIDENT_NOT_FOUND", "409,INCIDENT_ALREADY_JUSTIFIED,INCIDENT_ALREADY_JUSTIFIED", "503,SERVICE_UNAVAILABLE,SERVICE_UNAVAILABLE", "409,OTHER,UNEXPECTED"})
    void translatesFailures(int code, String error, Failure expected) {
        status = code;
        response = "{\"error\":\"" + error + "\"}";
        assertEquals(expected, failureOf(service().justify("U101", late(Optional.empty()), "Médico")));
    }

    @Test
    void reportsThatThereIsNoResponse() {
        server.stop(0);
        assertEquals(Failure.NO_RESPONSE, failureOf(service().findStatus("U101")));
    }

    private HttpPresenceService service() {
        return new HttpPresenceService(json);
    }

    private static Incident late(Optional<Justification> justification) {
        return new Incident(Incident.Type.LATE_ARRIVAL, DAY, START, Duration.ofMinutes(20), justification);
    }

    private static Failure failureOf(CompletableFuture<?> task) {
        return ServiceException.failureOf(assertThrows(CompletionException.class, task::join));
    }
}
