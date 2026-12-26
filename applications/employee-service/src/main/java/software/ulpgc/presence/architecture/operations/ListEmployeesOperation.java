package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeSerializer;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

public class ListEmployeesOperation implements Operation {
    private final EmployeeStore employees;
    private final EmployeeSerializer serializer;

    public ListEmployeesOperation(EmployeeStore employees, EmployeeSerializer serializer) {
        this.employees = employees;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(employees.findAll()));
    }
}
