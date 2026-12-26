package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class JsonHttpClient {
    private final Gson gson = new Gson();
    private final HttpClient client;
    private final String baseUrl;
    private final Duration timeout;

    public JsonHttpClient(HttpClient client, String baseUrl, Duration timeout) {
        this.client = client;
        this.baseUrl = baseUrl;
        this.timeout = timeout;
    }

    <T> CompletableFuture<T> send(String method, String path, Class<T> type) {
        return send(method, path, BodyPublishers.noBody(), type);
    }

    <T> CompletableFuture<T> send(String method, String path, Object body, Class<T> type) {
        return send(method, path, BodyPublishers.ofString(gson.toJson(body)), type);
    }

    private <T> CompletableFuture<T> send(String method, String path, BodyPublisher body, Class<T> type) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).method(method, body).timeout(timeout).build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .exceptionally(error -> {
                    throw new CompletionException(new ServiceException(Failure.NO_RESPONSE));
                })
                .thenApply(response -> read(response, type));
    }

    private <T> T read(HttpResponse<String> response, Class<T> type) {
        if (response.statusCode() / 100 != 2) throw new ServiceException(failureIn(response));
        return parse(response.body(), type);
    }

    private Failure failureIn(HttpResponse<String> response) {
        if (response.statusCode() == 502 || response.statusCode() == 504) return Failure.NO_RESPONSE;
        ErrorResponse error = parse(response.body(), ErrorResponse.class);
        return error == null ? Failure.UNEXPECTED : Failure.of(error.error());
    }

    private <T> T parse(String body, Class<T> type) {
        try {
            return gson.fromJson(body, type);
        } catch (JsonParseException e) {
            throw new ServiceException(Failure.UNEXPECTED);
        }
    }

    private record ErrorResponse(String error) {
    }
}
