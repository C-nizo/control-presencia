package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

import java.time.Clock;

public class DeactivateEmployeeOperation implements Operation {
    private final EmployeeStore employees;
    private final Clock clock;

    public DeactivateEmployeeOperation(EmployeeStore employees, Clock clock) {
        this.employees = employees;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        if (!employees.deactivate(RequestedEmployee.idIn(input), clock.instant())) throw new OperationException(Failure.EMPLOYEE_NOT_FOUND);
        return Output.noContent();
    }
}
