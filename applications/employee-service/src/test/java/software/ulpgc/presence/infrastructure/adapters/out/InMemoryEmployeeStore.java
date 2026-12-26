package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryEmployeeStore implements EmployeeStore {
    private final Map<EmployeeId, Employee> employees = new ConcurrentHashMap<>();

    @Override
    public boolean add(Employee employee) {
        return employees.putIfAbsent(employee.id(), employee) == null;
    }

    @Override
    public Optional<Employee> find(EmployeeId id) {
        return Optional.ofNullable(employees.get(id));
    }

    @Override
    public List<Employee> findAll() {
        return employees.values().stream().sorted(Comparator.comparing(employee -> employee.id().value())).toList();
    }

    @Override
    public boolean deactivate(EmployeeId id, Instant instant) {
        return employees.computeIfPresent(id, (key, employee) ->
                new Employee(key, employee.name(), Optional.of(employee.deactivatedAt().orElse(instant)))) != null;
    }
}
