package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ConsulServiceRegistrarTest {
    private HttpServer consul;
    private int status = 200;
    private String method;
    private String body;

    @BeforeEach
    void startConsul() throws IOException {
        consul = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        consul.createContext("/v1/agent/service/register", exchange -> {
            method = exchange.getRequestMethod();
            body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        consul.start();
    }

    @AfterEach
    void stopConsul() {
        consul.stop(0);
    }

    @Test
    void registersTheInstanceWithItsHealthCheck() throws Exception {
        registrar().register("tracking-1", "tracking-service", 8074);
        JsonObject registration = JsonParser.parseString(body).getAsJsonObject();
        JsonObject check = registration.getAsJsonObject("Check");
        assertEquals("PUT", method);
        assertEquals("tracking-1", registration.get("ID").getAsString());
        assertEquals("tracking-service", registration.get("Name").getAsString());
        assertEquals("host.docker.internal", registration.get("Address").getAsString());
        assertEquals(8074, registration.get("Port").getAsInt());
        assertEquals("http://host.docker.internal:8074/health", check.get("HTTP").getAsString());
        assertEquals("5s", check.get("Interval").getAsString());
        assertEquals(3, check.get("FailuresBeforeCritical").getAsInt());
    }

    @Test
    void reportsRejectedRegistrations() {
        status = 503;
        assertThrows(IOException.class, () -> registrar().register("tracking-1", "tracking-service", 8074));
    }

    private ConsulServiceRegistrar registrar() {
        return new ConsulServiceRegistrar("http://127.0.0.1:" + consul.getAddress().getPort());
    }
}
