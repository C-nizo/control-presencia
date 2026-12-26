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
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class HttpTrackingServiceTest {
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final BuildingId BUILDING = new BuildingId("A20");
    private static final TrackingEvent EVENT = new TrackingEvent(3, BUILDING, Instant.parse("2027-01-04T08:00:00Z"), TrackingEvent.Type.IN);
    private static final String EVENT_JSON = """
            {"id":"e3","employeeId":"U101","buildingId":"A20","sequence":3,"ts":"2027-01-04T08:00:00Z","type":"IN","origin":"DEVICE"}""";
    private final CountDownLatch release = new CountDownLatch(1);
    private HttpClient client;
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
        server.createContext("/slow", exchange -> {
            awaitRelease();
            exchange.close();
        });
        server.start();
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void stopServer() {
        release.countDown();
        client.shutdownNow();
        server.stop(0);
    }

    @Test
    void readsTheState() {
        response = "{\"inside\":true,\"lastEvent\":" + EVENT_JSON + "}";
        assertEquals(new EmployeeTrack(EMPLOYEE, Optional.of(EVENT)), service("/api").findTrack(EMPLOYEE).join());
        assertEquals("GET /api/tracking/employees/U101/state", request);
        response = "{\"inside\":false}";
        assertEquals(new EmployeeTrack(EMPLOYEE, Optional.empty()), service("/api").findTrack(EMPLOYEE).join());
    }

    @Test
    void recordsAClockingWithoutSendingAnyTime() {
        status = 201;
        response = EVENT_JSON;
        assertEquals(EVENT, service("/api").record(EMPLOYEE, BUILDING, TrackingEvent.Type.IN).join());
        assertEquals("POST /api/tracking/events", request);
        assertEquals(JsonParser.parseString("{\"employeeId\":\"U101\",\"buildingId\":\"A20\",\"type\":\"IN\"}"), JsonParser.parseString(requestBody));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "409|{\"error\":\"DUPLICATE_CLOCK_IN\"}|DUPLICATE_CLOCK_IN|false",
            "503|{\"error\":\"SERVICE_UNAVAILABLE\"}|SERVICE_UNAVAILABLE|false",
            "500|{\"error\":\"INTERNAL_ERROR\"}|UNEXPECTED|true",
            "502|<html>Bad Gateway</html>|NO_RESPONSE|true",
            "504|<html>Gateway Time-out</html>|NO_RESPONSE|true",
            "404|<html>Not Found</html>|UNEXPECTED|true",
            "201|not json|UNEXPECTED|true"
    })
    void distinguishesRejectionsFromDoubtfulResults(int code, String body, Failure expected, boolean doubt) {
        status = code;
        response = body;
        Failure failure = failureOf(service("/api").record(EMPLOYEE, BUILDING, TrackingEvent.Type.IN));
        assertEquals(expected, failure);
        assertEquals(doubt, failure.leavesDoubt());
    }

    @Test
    void aRequestWithoutAnswerIsDoubtful() {
        assertEquals(Failure.NO_RESPONSE, failureOf(service("/slow").record(EMPLOYEE, BUILDING, TrackingEvent.Type.IN)));
    }

    private HttpTrackingService service(String path) {
        Duration timeout = path.equals("/slow") ? Duration.ofMillis(300) : Duration.ofSeconds(40);
        return new HttpTrackingService(new JsonHttpClient(client, "http://127.0.0.1:" + server.getAddress().getPort() + path, timeout));
    }

    private Failure failureOf(CompletableFuture<?> task) {
        return ServiceException.failureOf(assertThrows(CompletionException.class, task::join));
    }

    private void awaitRelease() {
        try {
            release.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
