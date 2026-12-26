package software.ulpgc.presence.architecture.model;

import java.time.Instant;
import java.util.Optional;

public record Employee(EmployeeId id, Optional<Instant> deactivatedAt) {
    public boolean isActiveAt(Instant instant) {
        return deactivatedAt.map(instant::isBefore).orElse(true);
    }
}
