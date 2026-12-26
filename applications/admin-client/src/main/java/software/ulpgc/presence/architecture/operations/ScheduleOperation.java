package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.model.Schedule;
import software.ulpgc.presence.architecture.ports.in.ScheduleInteraction;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ScheduleOperation implements ScheduleInteraction {
    private final ScheduleService service;

    public ScheduleOperation(ScheduleService service) {
        this.service = service;
    }

    @Override
    public CompletableFuture<List<SavedSchedule>> findAll() {
        return service.findAll();
    }

    @Override
    public CompletableFuture<Void> add(Schedule schedule) {
        return service.add(schedule);
    }
}
