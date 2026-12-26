package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public class ConsulServiceRegistrar {
    private static final String HOST = "host.docker.internal";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final int FAILURES_BEFORE_CRITICAL = 3;
    private final String consulAddress;

    public ConsulServiceRegistrar(String consulAddress) {
        this.consulAddress = consulAddress;
    }

    public void register(String id, String serviceName, int port) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<Void> response = client.send(requestWith(registrationJson(id, serviceName, port)), HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) throw new IOException("Consul rejected the registration: HTTP " + response.statusCode());
        }
    }

    private HttpRequest requestWith(String json) {
        return HttpRequest.newBuilder(URI.create(consulAddress + "/v1/agent/service/register"))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
    }

    private String registrationJson(String id, String serviceName, int port) {
        return new Gson().toJson(Map.of(
                "ID", id,
                "Name", serviceName,
                "Address", HOST,
                "Port", port,
                "Check", Map.of(
                        "HTTP", "http://" + HOST + ":" + port + "/health",
                        "Interval", "5s",
                        "Timeout", "2s",
                        "FailuresBeforeCritical", FAILURES_BEFORE_CRITICAL,
                        "DeregisterCriticalServiceAfter", "10m"
                )
        ));
    }
}
