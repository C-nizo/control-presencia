package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public record ExpectedShift(LocalDate date, ShiftType type, Instant start, Instant end) {
    public Duration duration() {
        return Duration.between(start, end);
    }
}
