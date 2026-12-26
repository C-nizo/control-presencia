package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

public record ExpectedShift(LocalDate date, ShiftType type, Instant start, Instant end) {
    public Duration duration() {
        return Duration.between(start, end);
    }

    public Optional<ExpectedShift> until(Instant instant) {
        if (!start.isBefore(instant)) return Optional.empty();
        return Optional.of(end.isAfter(instant) ? new ExpectedShift(date, type, start, instant) : this);
    }
}
