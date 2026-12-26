package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.*;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssignmentHistoryTest {
    private static final LocalDate FIRST = LocalDate.of(2027, 1, 1);
    private static final LocalDate LAST = LocalDate.of(2027, 1, 31);
    private final Assignment january = assignment("january", new Period(FIRST, LAST));
    private final AssignmentHistory history = new AssignmentHistory(List.of(january));

    @Test
    void acceptsAnAssignmentThatStartsTheDayAfter() {
        Assignment next = assignment("next", Period.startingOn(LAST.plusDays(1)));
        assertEquals(List.of(january, next), history.with(next).assignments());
        assertEquals(List.of(january), history.assignments());
    }

    @Test
    void rejectsAnAssignmentThatSharesADay() {
        Assignment next = assignment("next", Period.startingOn(LAST));
        assertEquals(Failure.ASSIGNMENT_OVERLAP, failureOf(() -> history.with(next)));
    }

    @Test
    void acceptsANewAssignmentAfterClosingTheOpenOne() {
        Assignment open = assignment("open", Period.startingOn(FIRST));
        Assignment next = assignment("next", Period.startingOn(LAST));
        assertEquals(Failure.ASSIGNMENT_OVERLAP, failureOf(() -> new AssignmentHistory(List.of(open)).with(next)));
        AssignmentHistory closed = new AssignmentHistory(List.of(open.closedOn(LAST.minusDays(1))));
        assertEquals(2, closed.with(next).assignments().size());
    }

    @Test
    void findsTheAssignmentsValidInAPeriod() {
        Assignment next = assignment("next", Period.startingOn(LAST.plusDays(1)));
        AssignmentHistory both = history.with(next);
        assertEquals(List.of(january), both.validIn(new Period(FIRST, FIRST)));
        assertEquals(List.of(january, next), both.validIn(new Period(LAST, LAST.plusDays(1))));
    }

    @Test
    void distinguishesAMissingScheduleFromADateOutOfPeriod() {
        Period february = new Period(LAST.plusDays(1), LAST.plusDays(28));
        assertEquals(Failure.NO_ASSIGNED_SCHEDULE, failureOf(() -> new AssignmentHistory(List.of()).validIn(february)));
        assertEquals(Failure.DATE_OUT_OF_ASSIGNMENT, failureOf(() -> history.validIn(february)));
    }

    private Failure failureOf(Runnable action) {
        return assertThrows(OperationException.class, action::run).failure();
    }

    private Assignment assignment(String id, Period period) {
        return new Assignment(new AssignmentId(id), new EmployeeId("employee"), new ScheduleId("office"), period);
    }
}
