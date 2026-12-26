package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryBuildingStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BuildingServiceTest {
    private static final String MAIN_BUILDING = "{\"id\":\"A101\",\"name\":\"Main Example\"}";
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        app = new BuildingService("node-test", new InMemoryBuildingStore()).createApp().start("127.0.0.1", 0);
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
    void registersAndRetrievesBuildings() throws Exception {
        String expected = "{\"id\":\"A101\",\"name\":\"Main Example\",\"active\":true}";
        assertResponse(201, expected, send("POST", "/buildings", MAIN_BUILDING));
        assertResponse(200, expected, send("GET", "/buildings/A101", ""));
        assertResponse(200, "{\"buildings\":[" + expected + "]}", send("GET", "/buildings", ""));
    }

    @Test
    void deactivatedBuildingsRemainConsultable() throws Exception {
        send("POST", "/buildings", MAIN_BUILDING);
        assertResponse(204, "", send("DELETE", "/buildings/A101", ""));
        assertResponse(200, "{\"id\":\"A101\",\"name\":\"Main Example\",\"active\":false}", send("GET", "/buildings/A101", ""));
        assertResponse(409, "{\"error\":\"BUILDING_ALREADY_EXISTS\"}", send("POST", "/buildings", MAIN_BUILDING));
    }

    @Test
    void reportsUnknownBuildings() throws Exception {
        String expected = "{\"error\":\"BUILDING_NOT_FOUND\"}";
        assertResponse(404, expected, send("GET", "/buildings/A999", ""));
        assertResponse(404, expected, send("GET", "/buildings/not-valid", ""));
        assertResponse(404, expected, send("DELETE", "/buildings/A999", ""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "{\"id\":\"A101\"}", "{\"name\":\"Ada\"}", "{\"id\":\"u1\",\"name\":\"Ada\"}", "{\"id\":\"A101\",\"name\":\" \"}", "{\"id\":\"A101\",\"name\":{}}"})
    void rejectsInvalidRequests(String body) throws Exception {
        assertResponse(400, "{\"error\":\"INVALID_REQUEST\"}", send("POST", "/buildings", body));
        assertResponse(200, "{\"buildings\":[]}", send("GET", "/buildings", ""));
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
