package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public record ExpectedShift(LocalDate date, ShiftType type, Instant start, Instant end) {
    public boolean isInProgressAt(Instant instant) {
        return !start.isAfter(instant) && end.isAfter(instant);
    }

    public Duration duration() {
        return Duration.between(start, end);
    }
}
