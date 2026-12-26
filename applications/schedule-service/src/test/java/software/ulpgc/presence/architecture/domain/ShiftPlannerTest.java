package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.model.*;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ShiftPlannerTest {
    private static final LocalDate MONDAY_DATE = LocalDate.of(2027, 1, 4);
    private static final LocalDate SPRING_CHANGE = LocalDate.of(2027, 3, 28);
    private static final LocalDate AUTUMN_CHANGE = LocalDate.of(2027, 10, 31);
    private static final TimeSlot NIGHT = TimeSlot.between("22:00", "06:00");
    private final ShiftPlanner planner = new ShiftPlanner(ZoneId.of("Atlantic/Canary"));

    @Test
    void officeWeekExpectsFortyHours() {
        Schedule office = new ContinuousSchedule(Workdays.between(MONDAY, FRIDAY), TimeSlot.between("08:00", "16:00"));
        List<ExpectedShift> shifts = planner.plan(office, new Period(MONDAY_DATE, MONDAY_DATE.plusDays(6)));
        assertEquals(5, shifts.size());
        assertEquals(Duration.ofHours(40), total(shifts));
        assertEquals(new ExpectedShift(MONDAY_DATE, ShiftType.REGULAR, Instant.parse("2027-01-04T08:00:00Z"), Instant.parse("2027-01-04T16:00:00Z")), shifts.getFirst());
    }

    @Test
    void shopDayExpectsTwoShiftsAndExcludesTheBreak() {
        Schedule shop = new SplitSchedule(Workdays.between(MONDAY, SATURDAY), List.of(TimeSlot.between("09:00", "13:00"), TimeSlot.between("16:00", "20:00")));
        List<ExpectedShift> shifts = planner.plan(shop, day(MONDAY_DATE));
        assertEquals(List.of(Instant.parse("2027-01-04T09:00:00Z"), Instant.parse("2027-01-04T16:00:00Z")), shifts.stream().map(ExpectedShift::start).toList());
        assertEquals(Duration.ofHours(8), total(shifts));
    }

    @Test
    void nightShiftBelongsToTheDateItStarts() {
        ExpectedShift shift = planner.plan(nights(MONDAY_DATE), day(MONDAY_DATE)).getFirst();
        assertEquals(new ExpectedShift(MONDAY_DATE, ShiftType.REGULAR, Instant.parse("2027-01-04T22:00:00Z"), Instant.parse("2027-01-05T06:00:00Z")), shift);
    }

    @Test
    void guardCoversTwentyFourHours() {
        Schedule guards = RotatingSchedule.startingOn(MONDAY_DATE).guard(TimeSlot.between("08:00", "08:00")).rest().rest().build();
        List<ExpectedShift> shifts = planner.plan(guards, new Period(MONDAY_DATE, MONDAY_DATE.plusDays(3)));
        assertEquals(List.of(MONDAY_DATE, MONDAY_DATE.plusDays(3)), shifts.stream().map(ExpectedShift::date).toList());
        assertEquals(ShiftType.GUARD, shifts.getFirst().type());
        assertEquals(Duration.ofHours(24), shifts.getFirst().duration());
    }

    @Test
    void nightShiftLosesAnHourInSpring() {
        assertEquals(Duration.ofHours(7), total(planner.plan(nights(MONDAY_DATE), day(SPRING_CHANGE.minusDays(1)))));
    }

    @Test
    void nightShiftGainsAnHourInAutumn() {
        assertEquals(Duration.ofHours(9), total(planner.plan(nights(MONDAY_DATE), day(AUTUMN_CHANGE.minusDays(1)))));
    }

    @Test
    void timesThatDoNotExistMoveToTheClockChange() {
        Schedule early = new ContinuousSchedule(Workdays.between(MONDAY, SUNDAY), TimeSlot.between("01:45", "02:15"));
        ExpectedShift shift = planner.plan(early, day(SPRING_CHANGE)).getFirst();
        assertEquals(Instant.parse("2027-03-28T01:00:00Z"), shift.start());
        assertEquals(Duration.ofMinutes(15), shift.duration());
    }

    private Schedule nights(LocalDate cycleStart) {
        return RotatingSchedule.startingOn(cycleStart).shift(NIGHT).build();
    }

    private Period day(LocalDate date) {
        return new Period(date, date);
    }

    private Duration total(List<ExpectedShift> shifts) {
        return shifts.stream().map(ExpectedShift::duration).reduce(Duration.ZERO, Duration::plus);
    }
}
