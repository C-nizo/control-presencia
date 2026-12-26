package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.ports.out.EmployeeSerializer;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class JsonEmployeeSerializer implements EmployeeSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Employee employee) {
        return gson.toJson(EmployeeView.of(employee));
    }

    @Override
    public String serialize(List<Employee> employees) {
        return gson.toJson(Map.of("employees", employees.stream().map(EmployeeView::of).toList()));
    }

    private record EmployeeView(String id, String name, boolean active, String deactivatedAt) {
        static EmployeeView of(Employee employee) {
            return new EmployeeView(employee.id().value(), employee.name().value(), employee.active(), employee.deactivatedAt().map(Instant::toString).orElse(null));
        }
    }
}
