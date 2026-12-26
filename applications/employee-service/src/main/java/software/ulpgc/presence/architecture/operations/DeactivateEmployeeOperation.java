package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

public class DeactivateEmployeeOperation implements Operation {
    private final EmployeeStore employees;

    public DeactivateEmployeeOperation(EmployeeStore employees) {
        this.employees = employees;
    }

    @Override
    public Output execute(Input input) {
        if (!employees.deactivate(RequestedEmployee.idIn(input))) throw new OperationException(Failure.EMPLOYEE_NOT_FOUND);
        return Output.noContent();
    }
}
