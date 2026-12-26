package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.ScheduleId;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

public class ExpectedShiftCalculator {
    private final ShiftPlanner planner;
    private final Function<ScheduleId, NamedSchedule> schedules;

    public ExpectedShiftCalculator(ShiftPlanner planner, Function<ScheduleId, NamedSchedule> schedules) {
        this.planner = planner;
        this.schedules = schedules;
    }

    public List<ExpectedShift> shiftsIn(Period period, AssignmentHistory history, HolidayCalendar calendar) {
        return history.validIn(period).stream()
                .flatMap(assignment -> shiftsOf(assignment, period, calendar))
                .toList();
    }

    private Stream<ExpectedShift> shiftsOf(Assignment assignment, Period period, HolidayCalendar calendar) {
        NamedSchedule schedule = schedules.apply(assignment.schedule());
        return assignment.period().intersectionWith(period).stream()
                .flatMap(valid -> planner.plan(schedule.schedule(), valid).stream())
                .filter(shift -> calendar.keeps(shift, schedule));
    }
}
