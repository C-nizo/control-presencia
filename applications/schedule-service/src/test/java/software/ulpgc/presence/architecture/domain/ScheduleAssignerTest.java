package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SUNDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScheduleAssignerTest {
    private static final LocalDate CHANGE = LocalDate.of(2027, 2, 1);
    private static final ScheduleId NIGHTS = new ScheduleId("nights");
    private static final ScheduleId DAWN = new ScheduleId("dawn");
    private static final ScheduleId MORNING = new ScheduleId("morning");
    private static final ScheduleId GUARDS = new ScheduleId("guards");
    private final Map<ScheduleId, Schedule> schedules = Map.of(
            NIGHTS, daily("22:00", "06:00"),
            DAWN, daily("05:59", "13:00"),
            MORNING, daily("06:00", "14:00"),
            GUARDS, RotatingSchedule.startingOn(CHANGE.minusDays(1)).guard(TimeSlot.between("08:00", "08:00")).build()
    );
    private final ScheduleAssigner assigner = new ScheduleAssigner(new ExpectedShiftCalculator(new ShiftPlanner(ZoneId.of("Atlantic/Canary")), id -> new NamedSchedule(id, id.value(), false, schedules.get(id))));

    @Test
    void rejectsAScheduleThatStartsBeforeThePreviousNightShiftEnds() {
        AssignmentHistory nights = history(assignment(NIGHTS, before(CHANGE)));
        assertEquals(Failure.SHIFT_OVERLAP, failureOf(assignment(DAWN, Period.startingOn(CHANGE)), nights));
        assertEquals(1, nights.assignments().size());
    }

    @Test
    void acceptsAScheduleThatStartsWhenThePreviousNightShiftEnds() {
        AssignmentHistory nights = history(assignment(NIGHTS, before(CHANGE)));
        assertEquals(2, assigner.assign(assignment(MORNING, Period.startingOn(CHANGE)), nights).assignments().size());
    }

    @Test
    void acceptsTheOverlappingScheduleOneDayLater() {
        AssignmentHistory nights = history(assignment(NIGHTS, before(CHANGE)));
        assertEquals(2, assigner.assign(assignment(DAWN, Period.startingOn(CHANGE.plusDays(1))), nights).assignments().size());
    }

    @Test
    void rejectsAnEarlierScheduleWhoseLastShiftReachesTheNextOne() {
        AssignmentHistory dawn = history(assignment(DAWN, Period.startingOn(CHANGE)));
        assertEquals(Failure.SHIFT_OVERLAP, failureOf(assignment(NIGHTS, before(CHANGE)), dawn));
    }

    @Test
    void rejectsAScheduleThatStartsDuringAGuard() {
        AssignmentHistory guards = history(assignment(GUARDS, before(CHANGE)));
        assertEquals(Failure.SHIFT_OVERLAP, failureOf(assignment(MORNING, Period.startingOn(CHANGE)), guards));
    }

    @Test
    void rejectsSharedDatesBeforeComparingShifts() {
        AssignmentHistory nights = history(assignment(NIGHTS, Period.startingOn(CHANGE)));
        assertEquals(Failure.ASSIGNMENT_OVERLAP, failureOf(assignment(MORNING, Period.startingOn(CHANGE)), nights));
    }

    @Test
    void acceptsTheFirstAssignment() {
        assertEquals(1, assigner.assign(assignment(NIGHTS, Period.startingOn(CHANGE)), history()).assignments().size());
    }

    private Failure failureOf(Assignment assignment, AssignmentHistory history) {
        return assertThrows(OperationException.class, () -> assigner.assign(assignment, history)).failure();
    }

    private AssignmentHistory history(Assignment... assignments) {
        return new AssignmentHistory(List.of(assignments));
    }

    private Period before(LocalDate date) {
        return new Period(date.minusDays(10), date.minusDays(1));
    }

    private Assignment assignment(ScheduleId schedule, Period period) {
        return new Assignment(new AssignmentId(schedule.value()), new EmployeeId("employee"), schedule, period);
    }

    private Schedule daily(String start, String end) {
        return new ContinuousSchedule(Workdays.between(MONDAY, SUNDAY), TimeSlot.between(start, end));
    }
}
