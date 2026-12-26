package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpectedShiftCalculatorTest {
    private static final LocalDate MONDAY_DATE = LocalDate.of(2027, 1, 4);
    private static final ScheduleId OFFICE = new ScheduleId("office");
    private static final ScheduleId GUARDS = new ScheduleId("guards");
    private static final ScheduleId NURSES = new ScheduleId("nurses");
    private static final ScheduleId NIGHTS = new ScheduleId("nights");
    private final Map<ScheduleId, NamedSchedule> schedules = Map.of(
            OFFICE, named(OFFICE, false, new ContinuousSchedule(Workdays.between(MONDAY, FRIDAY), TimeSlot.between("08:00", "16:00"))),
            GUARDS, named(GUARDS, false, RotatingSchedule.startingOn(MONDAY_DATE).guard(TimeSlot.between("08:00", "08:00")).rest().rest().build()),
            NURSES, named(NURSES, true, RotatingSchedule.startingOn(MONDAY_DATE).shift(TimeSlot.between("22:00", "06:00")).build()),
            NIGHTS, named(NIGHTS, false, RotatingSchedule.startingOn(MONDAY_DATE.minusDays(1)).shift(TimeSlot.between("22:00", "06:00")).build())
    );
    private final ExpectedShiftCalculator calculator = new ExpectedShiftCalculator(new ShiftPlanner(ZoneId.of("Atlantic/Canary")), schedules::get);

    @Test
    void appliesEachScheduleOnlyWhileItIsAssigned() {
        AssignmentHistory history = new AssignmentHistory(List.of(
                assignment("first", OFFICE, new Period(MONDAY_DATE, MONDAY_DATE.plusDays(1))),
                assignment("second", GUARDS, Period.startingOn(MONDAY_DATE.plusDays(2)))
        ));
        List<ExpectedShift> shifts = calculator.shiftsIn(new Period(MONDAY_DATE, MONDAY_DATE.plusDays(6)), history, HolidayCalendar.empty());
        assertEquals(List.of(MONDAY_DATE, MONDAY_DATE.plusDays(1), MONDAY_DATE.plusDays(3), MONDAY_DATE.plusDays(6)), shifts.stream().map(ExpectedShift::date).toList());
        assertEquals(Duration.ofHours(64), shifts.stream().map(ExpectedShift::duration).reduce(Duration.ZERO, Duration::plus));
    }

    @Test
    void expectsNothingOnARestDayOfAnAssignedSchedule() {
        AssignmentHistory history = new AssignmentHistory(List.of(assignment("office", OFFICE, Period.startingOn(MONDAY_DATE))));
        LocalDate sunday = MONDAY_DATE.plusDays(6);
        assertEquals(List.of(), calculator.shiftsIn(new Period(sunday, sunday), history, HolidayCalendar.empty()));
    }

    @Test
    void rejectsAPeriodAfterTheAssignmentExpired() {
        AssignmentHistory history = new AssignmentHistory(List.of(assignment("office", OFFICE, new Period(MONDAY_DATE, MONDAY_DATE))));
        LocalDate tuesday = MONDAY_DATE.plusDays(1);
        OperationException exception = assertThrows(OperationException.class, () -> calculator.shiftsIn(new Period(tuesday, tuesday), history, HolidayCalendar.empty()));
        assertEquals(Failure.DATE_OUT_OF_ASSIGNMENT, exception.failure());
    }

    @Test
    void holidaySuspendsRegularShifts() {
        assertEquals(List.of(), shiftsOnHoliday(OFFICE));
    }

    @Test
    void holidayKeepsGuards() {
        assertEquals(List.of(ShiftType.GUARD), shiftsOnHoliday(GUARDS));
    }

    @Test
    void holidayKeepsEveryShiftOfASchedulePreparedForHolidays() {
        assertEquals(List.of(ShiftType.REGULAR), shiftsOnHoliday(NURSES));
    }

    @Test
    void holidayOnlyAffectsShiftsThatStartOnItsDate() {
        AssignmentHistory history = new AssignmentHistory(List.of(assignment("nights", NIGHTS, Period.startingOn(MONDAY_DATE.minusDays(1)))));
        List<ExpectedShift> shifts = calculator.shiftsIn(new Period(MONDAY_DATE.minusDays(1), MONDAY_DATE.plusDays(1)), history, holidayOn(MONDAY_DATE));
        assertEquals(List.of(MONDAY_DATE.minusDays(1), MONDAY_DATE.plusDays(1)), shifts.stream().map(ExpectedShift::date).toList());
    }

    private List<ShiftType> shiftsOnHoliday(ScheduleId schedule) {
        AssignmentHistory history = new AssignmentHistory(List.of(assignment("any", schedule, Period.startingOn(MONDAY_DATE))));
        return calculator.shiftsIn(new Period(MONDAY_DATE, MONDAY_DATE), history, holidayOn(MONDAY_DATE)).stream().map(ExpectedShift::type).toList();
    }

    private HolidayCalendar holidayOn(LocalDate date) {
        return new HolidayCalendar(List.of(new Holiday(date, "Holiday")));
    }

    private static NamedSchedule named(ScheduleId id, boolean worksOnHolidays, Schedule schedule) {
        return new NamedSchedule(id, id.value(), worksOnHolidays, schedule);
    }

    private Assignment assignment(String id, ScheduleId schedule, Period period) {
        return new Assignment(new AssignmentId(id), new EmployeeId("employee"), schedule, period);
    }
}
