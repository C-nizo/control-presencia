package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;

class RequestedEmployee {
    static Employee with(EmployeeId id, EmployeeService employees) {
        return employees.find(id).orElseThrow(() -> new OperationException(Failure.EMPLOYEE_NOT_FOUND));
    }
}
