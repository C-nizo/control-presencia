package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.model.AssignedSchedule;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.SavedSchedule;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AssignmentInteraction {
    CompletableFuture<List<AssignedSchedule>> findOf(DirectoryEntry employee);
    CompletableFuture<Void> assign(DirectoryEntry employee, SavedSchedule schedule, Period period);
    CompletableFuture<Void> end(AssignedSchedule assigned, LocalDate date);
}
