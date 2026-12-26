package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PeriodTest {
    private static final LocalDate FIRST = LocalDate.of(2027, 1, 1);
    private static final LocalDate LAST = LocalDate.of(2027, 1, 31);
    private final Period january = new Period(FIRST, LAST);

    @Test
    void includesBothLimits() {
        assertTrue(january.contains(FIRST));
        assertTrue(january.contains(LAST));
        assertFalse(january.contains(FIRST.minusDays(1)));
        assertFalse(january.contains(LAST.plusDays(1)));
    }

    @Test
    void cannotEndBeforeItStarts() {
        assertThrows(IllegalArgumentException.class, () -> new Period(LAST, FIRST));
    }

    @Test
    void intersectsOnlyOnSharedDates() {
        assertEquals(Optional.of(new Period(LAST, LAST)), january.intersectionWith(Period.startingOn(LAST)));
        assertEquals(Optional.empty(), january.intersectionWith(Period.startingOn(LAST.plusDays(1))));
    }

    @Test
    void openPeriodCanBeClosedOnOneOfItsDates() {
        Period open = Period.startingOn(FIRST);
        assertTrue(open.isOpen());
        assertEquals(january, open.closedOn(LAST));
        assertThrows(IllegalArgumentException.class, () -> open.closedOn(FIRST.minusDays(1)));
    }

    @Test
    void closedPeriodCannotBeExtended() {
        assertFalse(january.isOpen());
        assertThrows(IllegalArgumentException.class, () -> january.closedOn(LAST.plusDays(1)));
    }

    @Test
    void listsEveryDate() {
        assertEquals(List.of(FIRST, FIRST.plusDays(1)), new Period(FIRST, FIRST.plusDays(1)).dates().toList());
    }
}
