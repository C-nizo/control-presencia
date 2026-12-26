package software.ulpgc.presence.architecture.model;

import java.time.Instant;
import java.util.Optional;

public record Employee(EmployeeId id, EmployeeName name, Optional<Instant> deactivatedAt) {
    public static Employee registered(String id, String name) {
        return new Employee(new EmployeeId(id), new EmployeeName(name), Optional.empty());
    }

    public Employee deactivated(Instant instant) {
        return new Employee(id, name, Optional.of(deactivatedAt.orElse(instant)));
    }

    public boolean active() {
        return deactivatedAt.isEmpty();
    }
}
