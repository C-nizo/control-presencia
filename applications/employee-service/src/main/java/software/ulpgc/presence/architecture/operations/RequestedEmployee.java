package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.in.Operation.Input;

class RequestedEmployee {
    static EmployeeId idIn(Input input) {
        try {
            return new EmployeeId(input.require("employeeId"));
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.EMPLOYEE_NOT_FOUND);
        }
    }
}
