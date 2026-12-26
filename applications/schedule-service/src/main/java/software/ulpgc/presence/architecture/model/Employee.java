package software.ulpgc.presence.architecture.model;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public record Employee(EmployeeId id, Optional<Instant> deactivatedAt) {
    public boolean active() {
        return deactivatedAt.isEmpty();
    }

    public List<ExpectedShift> requiredShiftsIn(List<ExpectedShift> shifts) {
        return deactivatedAt
                .map(instant -> shifts.stream().flatMap(shift -> shift.until(instant).stream()).toList())
                .orElse(shifts);
    }
}
