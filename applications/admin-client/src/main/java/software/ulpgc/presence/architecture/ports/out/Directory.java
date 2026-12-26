package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.DirectoryEntry;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Directory {
    CompletableFuture<List<DirectoryEntry>> findAll();
    CompletableFuture<Void> add(String id, String name);
    CompletableFuture<Void> deactivate(String id);
}
