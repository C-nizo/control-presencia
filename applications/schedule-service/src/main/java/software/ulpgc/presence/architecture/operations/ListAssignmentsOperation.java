package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.AssignmentSerializer;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;

public class ListAssignmentsOperation implements Operation {
    private final AssignmentStore assignments;
    private final AssignmentSerializer serializer;

    public ListAssignmentsOperation(AssignmentStore assignments, AssignmentSerializer serializer) {
        this.assignments = assignments;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(assignments.findOf(new EmployeeId(input.require("employeeId")))));
    }
}
