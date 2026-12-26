package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public record Stay(Instant entry, Optional<Instant> exit) {
    public boolean isOpen() {
        return exit.isEmpty();
    }

    public Duration duration() {
        return exit.map(end -> Duration.between(entry, end)).orElse(Duration.ZERO);
    }

    public Duration overlapWith(ExpectedShift shift, Instant now) {
        Instant start = entry.isAfter(shift.start()) ? entry : shift.start();
        Instant lastPresence = exit.orElse(now);
        Instant end = lastPresence.isBefore(shift.end()) ? lastPresence : shift.end();
        return end.isAfter(start) ? Duration.between(start, end) : Duration.ZERO;
    }

    public boolean overlaps(ExpectedShift shift, Instant now) {
        return overlapWith(shift, now).isPositive();
    }
}
