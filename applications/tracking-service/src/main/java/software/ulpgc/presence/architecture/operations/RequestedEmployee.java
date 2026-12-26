package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.in.Operation.Input;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;

class RequestedEmployee {
    static EmployeeId idIn(Input input, EmployeeService employees) {
        EmployeeId id = new EmployeeId(input.require("employeeId"));
        return employees.find(id).orElseThrow(() -> new OperationException(Failure.EMPLOYEE_NOT_FOUND)).id();
    }
}
