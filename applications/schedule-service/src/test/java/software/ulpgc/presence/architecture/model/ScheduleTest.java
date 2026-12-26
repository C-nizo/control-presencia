package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScheduleTest {
    private static final LocalDate MONDAY_DATE = LocalDate.of(2027, 1, 4);
    private static final LocalDate SUNDAY_DATE = LocalDate.of(2027, 1, 10);
    private static final TimeSlot OFFICE = TimeSlot.between("08:00", "16:00");
    private static final TimeSlot MORNING = TimeSlot.between("09:00", "13:00");
    private static final TimeSlot AFTERNOON = TimeSlot.between("16:00", "20:00");
    private static final TimeSlot NIGHT = TimeSlot.between("22:00", "06:00");
    private static final TimeSlot FULL_DAY = TimeSlot.between("08:00", "08:00");

    @Test
    void continuousScheduleHasOneShiftOnWorkdays() {
        Schedule office = new ContinuousSchedule(Workdays.between(MONDAY, FRIDAY), OFFICE);
        assertEquals(List.of(Shift.regular(OFFICE)), office.shiftsOn(MONDAY_DATE));
        assertEquals(List.of(), office.shiftsOn(SUNDAY_DATE));
    }

    @Test
    void splitScheduleHasItsShiftsInOrder() {
        Schedule shop = new SplitSchedule(Workdays.between(MONDAY, SATURDAY), List.of(AFTERNOON, MORNING));
        assertEquals(List.of(Shift.regular(MORNING), Shift.regular(AFTERNOON)), shop.shiftsOn(MONDAY_DATE));
        assertEquals(List.of(), shop.shiftsOn(SUNDAY_DATE));
    }

    @Test
    void splitScheduleNeedsTwoSlots() {
        assertThrows(IllegalArgumentException.class, () -> split(MORNING));
    }

    @Test
    void splitScheduleAcceptsAdjacentSlots() {
        assertEquals(2, split(MORNING, TimeSlot.between("13:00", "17:00")).slots().size());
    }

    @Test
    void splitScheduleRejectsOverlappingSlots() {
        assertThrows(IllegalArgumentException.class, () -> split(MORNING, TimeSlot.between("12:59", "17:00")));
    }

    @Test
    void splitScheduleRejectsSlotsThatReachTheNextDayStart() {
        assertThrows(IllegalArgumentException.class, () -> split(MORNING, TimeSlot.between("20:00", "09:01")));
    }

    @Test
    void rotatingScheduleRepeatsShiftsGuardsAndRests() {
        Schedule hospital = hospital();
        assertEquals(List.of(Shift.regular(NIGHT)), hospital.shiftsOn(MONDAY_DATE));
        assertEquals(List.of(Shift.regular(NIGHT)), hospital.shiftsOn(MONDAY_DATE.plusDays(1)));
        assertEquals(List.of(), hospital.shiftsOn(MONDAY_DATE.plusDays(2)));
        assertEquals(List.of(Shift.guard(FULL_DAY)), hospital.shiftsOn(MONDAY_DATE.plusDays(3)));
        assertEquals(List.of(), hospital.shiftsOn(MONDAY_DATE.plusDays(5)));
        assertEquals(List.of(Shift.regular(NIGHT)), hospital.shiftsOn(MONDAY_DATE.plusDays(6)));
        assertEquals(List.of(Shift.guard(FULL_DAY)), hospital.shiftsOn(MONDAY_DATE.plusDays(603)));
    }

    @Test
    void rotatingScheduleHasNoShiftsBeforeItsCycleStarts() {
        assertEquals(List.of(), hospital().shiftsOn(MONDAY_DATE.minusDays(1)));
    }

    @Test
    void rotatingScheduleNeedsAShift() {
        assertThrows(IllegalArgumentException.class, () -> RotatingSchedule.startingOn(MONDAY_DATE).rest().build());
        assertThrows(IllegalArgumentException.class, () -> RotatingSchedule.startingOn(MONDAY_DATE).build());
    }

    @Test
    void rotatingScheduleRejectsAShiftThatReachesTheNextOne() {
        RotatingSchedule.Builder builder = RotatingSchedule.startingOn(MONDAY_DATE).shift(NIGHT).shift(TimeSlot.between("05:00", "13:00")).rest();
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void rotatingScheduleRejectsAnOverlapBetweenTheEndAndTheStartOfTheCycle() {
        RotatingSchedule.Builder builder = RotatingSchedule.startingOn(MONDAY_DATE).shift(TimeSlot.between("05:00", "13:00")).rest().shift(NIGHT);
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void rotatingScheduleAcceptsConsecutiveGuards() {
        assertEquals(1, RotatingSchedule.startingOn(MONDAY_DATE).guard(FULL_DAY).build().cycle().size());
    }

    @Test
    void schedulesDoNotChangeWithTheirSourceCollections() {
        List<TimeSlot> slots = new ArrayList<>(List.of(MORNING, AFTERNOON));
        SplitSchedule shop = new SplitSchedule(Workdays.between(MONDAY, FRIDAY), slots);
        slots.clear();
        RotatingSchedule.Builder builder = RotatingSchedule.startingOn(MONDAY_DATE).shift(NIGHT);
        RotatingSchedule rotation = builder.build();
        builder.rest();
        assertEquals(2, shop.slots().size());
        assertEquals(1, rotation.cycle().size());
    }

    @Test
    void workdaysCannotBeEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new Workdays(Set.<DayOfWeek>of()));
    }

    private SplitSchedule split(TimeSlot... slots) {
        return new SplitSchedule(Workdays.between(MONDAY, FRIDAY), List.of(slots));
    }

    private Schedule hospital() {
        return RotatingSchedule.startingOn(MONDAY_DATE).shift(NIGHT).shift(NIGHT).rest().guard(FULL_DAY).rest().rest().build();
    }
}
