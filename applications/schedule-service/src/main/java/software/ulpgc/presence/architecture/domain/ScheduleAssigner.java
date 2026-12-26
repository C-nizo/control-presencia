package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class ScheduleAssigner {
    private final ExpectedShiftCalculator calculator;

    public ScheduleAssigner(ExpectedShiftCalculator calculator) {
        this.calculator = calculator;
    }

    public AssignmentHistory assign(Assignment assignment, AssignmentHistory history) {
        AssignmentHistory updated = history.with(assignment);
        if (boundariesOf(assignment.period()).anyMatch(boundary -> hasOverlap(shiftsIn(boundary, updated))))
            throw new OperationException(Failure.SHIFT_OVERLAP);
        return updated;
    }

    private Stream<Period> boundariesOf(Period period) {
        Period opening = new Period(period.start().minusDays(1), period.start());
        return period.isOpen() ? Stream.of(opening) : Stream.of(opening, new Period(period.end(), period.end().plusDays(1)));
    }

    private List<ExpectedShift> shiftsIn(Period boundary, AssignmentHistory history) {
        return calculator.shiftsIn(boundary, history, HolidayCalendar.empty()).stream()
                .sorted(Comparator.comparing(ExpectedShift::start))
                .toList();
    }

    private boolean hasOverlap(List<ExpectedShift> shifts) {
        return IntStream.range(1, shifts.size())
                .anyMatch(index -> shifts.get(index - 1).end().isAfter(shifts.get(index).start()));
    }
}
