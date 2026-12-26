package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.ports.in.DirectoryInteraction;
import software.ulpgc.presence.architecture.ports.out.Directory;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DirectoryOperation implements DirectoryInteraction {
    private final Directory directory;

    public DirectoryOperation(Directory directory) {
        this.directory = directory;
    }

    @Override
    public CompletableFuture<List<DirectoryEntry>> findAll() {
        return directory.findAll();
    }

    @Override
    public CompletableFuture<List<DirectoryEntry>> findActive() {
        return directory.findAll().thenApply(entries -> entries.stream().filter(DirectoryEntry::active).toList());
    }

    @Override
    public CompletableFuture<Void> add(String id, String name) {
        return directory.add(id.strip().toUpperCase(), name.strip());
    }

    @Override
    public CompletableFuture<Void> deactivate(DirectoryEntry entry) {
        return directory.deactivate(entry.id());
    }
}
