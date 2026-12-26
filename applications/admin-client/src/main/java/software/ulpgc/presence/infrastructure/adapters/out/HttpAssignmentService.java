package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.out.AssignmentService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class HttpAssignmentService implements AssignmentService {
    private static final String ASSIGNMENTS = "/schedules/assignments";
    private final JsonHttpClient client;

    public HttpAssignmentService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<List<Assignment>> findOf(String employeeId) {
        return client.send("GET", ASSIGNMENTS + "?employeeId=" + employeeId, AssignmentsResponse.class).thenApply(AssignmentsResponse::toAssignments);
    }

    @Override
    public CompletableFuture<Void> assign(String employeeId, String scheduleId, Period period) {
        String to = period.to().map(LocalDate::toString).orElse(null);
        AssignmentRequest request = new AssignmentRequest(employeeId, scheduleId, period.from().toString(), to);
        return client.send("POST", ASSIGNMENTS, request, AssignmentResponse.class).thenAccept(saved -> {});
    }

    @Override
    public CompletableFuture<Void> end(String assignmentId, LocalDate date) {
        return client.send("PUT", ASSIGNMENTS + "/" + assignmentId + "/end", Map.of("date", date.toString()), AssignmentResponse.class)
                .thenAccept(saved -> {});
    }

    private record AssignmentRequest(String employeeId, String scheduleId, String from, String to) {
    }

    private record AssignmentsResponse(List<AssignmentResponse> assignments) {
        List<Assignment> toAssignments() {
            return assignments.stream().map(AssignmentResponse::toAssignment).toList();
        }
    }

    private record AssignmentResponse(String id, String scheduleId, String from, String to) {
        Assignment toAssignment() {
            return new Assignment(id, scheduleId, new Period(LocalDate.parse(from), Optional.ofNullable(to).map(LocalDate::parse)));
        }
    }
}
