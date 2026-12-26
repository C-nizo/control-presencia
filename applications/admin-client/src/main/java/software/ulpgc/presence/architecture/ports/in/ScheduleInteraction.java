package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.model.Schedule;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface ScheduleInteraction {
    CompletableFuture<List<SavedSchedule>> findAll();
    CompletableFuture<Void> add(Schedule schedule);
}
