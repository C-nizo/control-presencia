package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

public class JsonServiceClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);
    private final Gson gson = new Gson();
    private final HttpClient client;
    private final String collectionUrl;

    public JsonServiceClient(HttpClient client, String collectionUrl) {
        this.client = client;
        this.collectionUrl = collectionUrl;
    }

    <T> Optional<T> find(String id, Class<T> type) {
        HttpResponse<String> response = send(requestFor(id));
        if (response.statusCode() / 100 == 4) return Optional.empty();
        if (response.statusCode() != 200) throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        return Optional.ofNullable(parse(response.body(), type));
    }

    private HttpRequest requestFor(String id) {
        return HttpRequest.newBuilder(URI.create(collectionUrl + "/" + URLEncoder.encode(id, StandardCharsets.UTF_8)))
                .timeout(TIMEOUT)
                .build();
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }

    private <T> T parse(String body, Class<T> type) {
        try {
            return gson.fromJson(body, type);
        } catch (JsonParseException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }
}
