package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HttpEmployeeService implements EmployeeService {
    private final JsonHttpClient client;

    public HttpEmployeeService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<List<Employee>> findAll() {
        return client.send("GET", "/employees", EmployeesResponse.class).thenApply(EmployeesResponse::employees);
    }

    private record EmployeesResponse(List<Employee> employees) {
    }
}
