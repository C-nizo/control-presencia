package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeSerializer;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

public class RetrieveEmployeeOperation implements Operation {
    private final EmployeeStore employees;
    private final EmployeeSerializer serializer;

    public RetrieveEmployeeOperation(EmployeeStore employees, EmployeeSerializer serializer) {
        this.employees = employees;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Employee employee = employees.find(RequestedEmployee.idIn(input))
                .orElseThrow(() -> new OperationException(Failure.EMPLOYEE_NOT_FOUND));
        return Output.ok(serializer.serialize(employee));
    }
}
