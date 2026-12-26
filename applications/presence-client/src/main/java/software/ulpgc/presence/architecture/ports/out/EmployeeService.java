package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Employee;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface EmployeeService {
    CompletableFuture<List<Employee>> findAll();
}
