package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackingServiceTest {
    private Javalin app;
    private HttpClient client;

    @BeforeEach
    void startService() {
        app = Main.createApp("node-test").start("127.0.0.1", 0);
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void stopService() {
        client.close();
        app.stop();
    }

    @Test
    void respondsToHealthCheck() throws Exception {
        HttpResponse<String> response = get("/health");
        assertEquals(200, response.statusCode());
        assertEquals("OK", response.body());
    }

    @Test
    void identifiesTheRespondingNode() throws Exception {
        assertEquals("node-test", get("/health").headers().firstValue("X-Node").orElseThrow());
    }

    @Test
    void respondsNotFoundToUnknownRoute() throws Exception {
        assertEquals(404, get("/unknown").statusCode());
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        URI uri = URI.create("http://127.0.0.1:" + app.port() + path);
        return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }
}
