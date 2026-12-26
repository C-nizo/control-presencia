package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.in.HolidayInteraction;
import software.ulpgc.presence.architecture.ports.out.HolidayService;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HolidayOperation implements HolidayInteraction {
    private final HolidayService service;

    public HolidayOperation(HolidayService service) {
        this.service = service;
    }

    @Override
    public CompletableFuture<List<Holiday>> findAll() {
        return service.findAll().thenApply(holidays -> holidays.stream().sorted(Comparator.comparing(Holiday::date)).toList());
    }

    @Override
    public CompletableFuture<Void> add(Holiday holiday) {
        return service.add(holiday);
    }

    @Override
    public CompletableFuture<Void> remove(Holiday holiday) {
        return service.remove(holiday);
    }
}
