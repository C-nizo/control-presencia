package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.Schedule;
import software.ulpgc.presence.architecture.model.ScheduleId;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

public class ExpectedShiftCalculator {
    private final ShiftPlanner planner;
    private final Function<ScheduleId, Schedule> schedules;

    public ExpectedShiftCalculator(ShiftPlanner planner, Function<ScheduleId, Schedule> schedules) {
        this.planner = planner;
        this.schedules = schedules;
    }

    public List<ExpectedShift> shiftsIn(Period period, AssignmentHistory history) {
        return history.validIn(period).stream()
                .flatMap(assignment -> shiftsOf(assignment, period))
                .toList();
    }

    private Stream<ExpectedShift> shiftsOf(Assignment assignment, Period period) {
        return assignment.period().intersectionWith(period).stream()
                .flatMap(valid -> planner.plan(schedules.apply(assignment.schedule()), valid).stream());
    }
}
