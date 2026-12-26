package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.model.Schedule;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface ScheduleService {
    CompletableFuture<List<SavedSchedule>> findAll();
    CompletableFuture<Void> add(Schedule schedule);
}
