package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;

import java.net.http.HttpClient;
import java.time.Instant;
import java.util.Optional;

public class HttpEmployeeService implements EmployeeService {
    private final JsonServiceClient client;

    public HttpEmployeeService(HttpClient client, String baseUrl) {
        this.client = new JsonServiceClient(client, baseUrl + "/employees");
    }

    @Override
    public Optional<Employee> find(EmployeeId id) {
        return client.find(id.value(), EmployeeResponse.class)
                .filter(response -> id.value().equals(response.id))
                .map(response -> new Employee(id, Optional.ofNullable(response.deactivatedAt).map(Instant::parse)));
    }

    private record EmployeeResponse(String id, String deactivatedAt) {
    }
}
