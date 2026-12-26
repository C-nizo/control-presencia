package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExpectedShiftTest {
    private static final Instant START = Instant.parse("2027-01-04T22:00:00Z");
    private static final Instant END = Instant.parse("2027-01-05T06:00:00Z");
    private final ExpectedShift night = nightUntil(END);

    @Test
    void remainsWholeWhenItEndsBeforeTheLimit() {
        assertEquals(Optional.of(night), night.until(END));
        assertEquals(Optional.of(night), night.until(END.plusSeconds(1)));
    }

    @Test
    void isShortenedWhenTheLimitIsInside() {
        Instant midnight = Instant.parse("2027-01-05T00:00:00Z");
        assertEquals(Optional.of(nightUntil(midnight)), night.until(midnight));
    }

    @Test
    void disappearsWhenItDoesNotStartBeforeTheLimit() {
        assertEquals(Optional.empty(), night.until(START));
        assertEquals(Optional.empty(), night.until(START.minusSeconds(1)));
    }

    private ExpectedShift nightUntil(Instant end) {
        return new ExpectedShift(LocalDate.of(2027, 1, 4), ShiftType.REGULAR, START, end);
    }
}
