package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.AssignmentId;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.AssignmentSerializer;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;

import java.time.LocalDate;

public class EndAssignmentOperation implements Operation {
    private final AssignmentStore assignments;
    private final AssignmentSerializer serializer;

    public EndAssignmentOperation(AssignmentStore assignments, AssignmentSerializer serializer) {
        this.assignments = assignments;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Assignment assignment = assignments.find(new AssignmentId(input.require("assignmentId")))
                .orElseThrow(() -> new OperationException(Failure.ASSIGNMENT_NOT_FOUND));
        Assignment closed = closedOn(RequestedDate.in(input, "date"), assignment);
        assignments.updatePeriod(closed);
        return Output.ok(serializer.serialize(closed));
    }

    private Assignment closedOn(LocalDate date, Assignment assignment) {
        if (!assignment.period().contains(date)) throw new OperationException(Failure.DATE_OUT_OF_ASSIGNMENT);
        return assignment.closedOn(date);
    }
}
