package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeSlotTest {
    private static final LocalDate DATE = LocalDate.of(2027, 1, 4);

    @ParameterizedTest
    @CsvSource({"08:00,16:00,PT8H", "16:00,20:00,PT4H", "22:00,06:00,PT8H", "08:00,08:00,PT24H", "16:00,00:00,PT8H"})
    void measuresItsNominalDuration(String start, String end, Duration duration) {
        assertEquals(duration, TimeSlot.between(start, end).duration());
    }

    @Test
    void endsOnTheSameDateWhenTheEndIsLater() {
        assertEquals(DATE, TimeSlot.between("08:00", "16:00").endDateFrom(DATE));
    }

    @Test
    void endsOnTheNextDateWhenTheEndIsNotLater() {
        assertEquals(DATE.plusDays(1), TimeSlot.between("22:00", "06:00").endDateFrom(DATE));
        assertEquals(DATE.plusDays(1), TimeSlot.between("08:00", "08:00").endDateFrom(DATE));
    }
}
