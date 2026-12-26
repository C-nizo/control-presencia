package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.out.AssignmentSerializer;

import java.util.List;
import java.util.Map;

public class JsonAssignmentSerializer implements AssignmentSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Assignment assignment) {
        return gson.toJson(AssignmentView.of(assignment));
    }

    @Override
    public String serialize(List<Assignment> assignments) {
        return gson.toJson(Map.of("assignments", assignments.stream().map(AssignmentView::of).toList()));
    }

    private record AssignmentView(String id, String employeeId, String scheduleId, String from, String to) {
        static AssignmentView of(Assignment assignment) {
            Period period = assignment.period();
            return new AssignmentView(
                    assignment.id().value(),
                    assignment.employee().value(),
                    assignment.schedule().value(),
                    period.start().toString(),
                    period.isOpen() ? null : period.end().toString()
            );
        }
    }
}
