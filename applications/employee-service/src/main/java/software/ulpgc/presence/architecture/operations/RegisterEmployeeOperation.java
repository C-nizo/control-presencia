package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeSerializer;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

public class RegisterEmployeeOperation implements Operation {
    private final EmployeeStore employees;
    private final EmployeeSerializer serializer;

    public RegisterEmployeeOperation(EmployeeStore employees, EmployeeSerializer serializer) {
        this.employees = employees;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Employee employee = employeeIn(input);
        if (!employees.add(employee)) throw new OperationException(Failure.EMPLOYEE_ALREADY_EXISTS);
        return Output.created(serializer.serialize(employee));
    }

    private Employee employeeIn(Input input) {
        String id = input.require("id");
        String name = input.require("name");
        try {
            return Employee.registered(id, name);
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
