package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

public record Incident(Type type, LocalDate date, Instant start, Duration duration, Optional<Justification> justification) {
    public enum Type {
        LATE_ARRIVAL, EARLY_DEPARTURE, ABSENCE, MISSING_CLOCK_OUT, UNPLANNED_WORK
    }

    public boolean isJustified() {
        return justification.isPresent();
    }
}
