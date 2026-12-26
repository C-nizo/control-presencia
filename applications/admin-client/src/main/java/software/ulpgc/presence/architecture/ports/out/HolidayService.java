package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Holiday;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface HolidayService {
    CompletableFuture<List<Holiday>> findAll();
    CompletableFuture<Void> add(Holiday holiday);
    CompletableFuture<Void> remove(Holiday holiday);
}
