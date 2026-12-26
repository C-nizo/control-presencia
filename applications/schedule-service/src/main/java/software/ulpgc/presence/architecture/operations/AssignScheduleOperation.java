package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.AssignmentHistory;
import software.ulpgc.presence.architecture.domain.ScheduleAssigner;
import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.AssignmentId;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.AssignmentSerializer;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;

import java.util.List;

public class AssignScheduleOperation implements Operation {
    private final EmployeeService employees;
    private final AssignmentStore assignments;
    private final ScheduleAssigner assigner;
    private final AssignmentSerializer serializer;

    public AssignScheduleOperation(EmployeeService employees, AssignmentStore assignments, ScheduleAssigner assigner, AssignmentSerializer serializer) {
        this.employees = employees;
        this.assignments = assignments;
        this.assigner = assigner;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Assignment assignment = assignmentIn(input);
        requireActive(assignment.employee());
        List<Assignment> previous = assignments.findOf(assignment.employee());
        assigner.assign(assignment, new AssignmentHistory(previous));
        if (!assignments.add(assignment, previous.size())) throw new OperationException(Failure.ASSIGNMENT_CONFLICT);
        return Output.created(serializer.serialize(assignment));
    }

    private Assignment assignmentIn(Input input) {
        return new Assignment(
                AssignmentId.random(),
                new EmployeeId(input.require("employeeId")),
                new ScheduleId(input.require("scheduleId")),
                RequestedDate.periodIn(input)
        );
    }

    private void requireActive(EmployeeId id) {
        Employee employee = employees.find(id).orElseThrow(() -> new OperationException(Failure.EMPLOYEE_NOT_FOUND));
        if (!employee.active()) throw new OperationException(Failure.EMPLOYEE_INACTIVE);
    }
}
