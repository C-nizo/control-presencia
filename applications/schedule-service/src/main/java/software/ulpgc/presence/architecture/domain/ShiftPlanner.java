package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.Schedule;
import software.ulpgc.presence.architecture.model.Shift;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.zone.ZoneOffsetTransition;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class ShiftPlanner {
    private final ZoneId zone;

    public ShiftPlanner(ZoneId zone) {
        this.zone = zone;
    }

    public List<ExpectedShift> plan(Schedule schedule, Period period) {
        return period.dates().flatMap(date -> shiftsOn(date, schedule)).toList();
    }

    private Stream<ExpectedShift> shiftsOn(LocalDate date, Schedule schedule) {
        return schedule.shiftsOn(date).stream().map(shift -> expected(date, shift));
    }

    private ExpectedShift expected(LocalDate date, Shift shift) {
        return new ExpectedShift(
                date,
                shift.type(),
                instantOf(date.atTime(shift.slot().start())),
                instantOf(shift.slot().endDateFrom(date).atTime(shift.slot().end()))
        );
    }

    private Instant instantOf(LocalDateTime time) {
        return Optional.ofNullable(zone.getRules().getTransition(time))
                .filter(ZoneOffsetTransition::isGap)
                .map(ZoneOffsetTransition::getInstant)
                .orElseGet(() -> time.atZone(zone).toInstant());
    }
}
