package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.model.DirectoryEntry;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface DirectoryInteraction {
    CompletableFuture<List<DirectoryEntry>> findAll();
    CompletableFuture<List<DirectoryEntry>> findActive();
    CompletableFuture<Void> add(String id, String name);
    CompletableFuture<Void> deactivate(DirectoryEntry entry);
}
