package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.Period;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AssignmentService {
    CompletableFuture<List<Assignment>> findOf(String employeeId);
    CompletableFuture<Void> assign(String employeeId, String scheduleId, Period period);
    CompletableFuture<Void> end(String assignmentId, LocalDate date);
}
