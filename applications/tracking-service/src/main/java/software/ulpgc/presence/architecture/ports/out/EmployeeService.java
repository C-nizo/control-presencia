package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;

import java.util.Optional;

public interface EmployeeService {
    Optional<Employee> find(EmployeeId id);
}
