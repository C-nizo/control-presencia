package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.annotations.SerializedName;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.ports.out.Directory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class HttpDirectory implements Directory {
    private final JsonHttpClient client;
    private final String path;

    private HttpDirectory(JsonHttpClient client, String path) {
        this.client = client;
        this.path = path;
    }

    public static HttpDirectory ofEmployees(JsonHttpClient client) {
        return new HttpDirectory(client, "/employees");
    }

    public static HttpDirectory ofBuildings(JsonHttpClient client) {
        return new HttpDirectory(client, "/buildings");
    }

    @Override
    public CompletableFuture<List<DirectoryEntry>> findAll() {
        return client.send("GET", path, EntriesResponse.class).thenApply(EntriesResponse::entries);
    }

    @Override
    public CompletableFuture<Void> add(String id, String name) {
        return client.send("POST", path, Map.of("id", id, "name", name), DirectoryEntry.class).thenAccept(entry -> {});
    }

    @Override
    public CompletableFuture<Void> deactivate(String id) {
        return client.send("DELETE", path + "/" + id, Void.class);
    }

    private record EntriesResponse(@SerializedName(value = "employees", alternate = "buildings") List<DirectoryEntry> entries) {
    }
}
