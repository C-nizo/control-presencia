package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EmployeeStore {
    boolean add(Employee employee);
    Optional<Employee> find(EmployeeId id);
    List<Employee> findAll();
    boolean deactivate(EmployeeId id, Instant instant);
}
