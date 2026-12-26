package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.PresenceStatus;
import software.ulpgc.presence.architecture.model.Stay;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static software.ulpgc.presence.architecture.model.PresenceStatus.*;

public class PresenceStatusCalculator {
    private final ZoneId zone;
    private final Duration tolerance;

    public PresenceStatusCalculator(ZoneId zone, Duration tolerance) {
        this.zone = zone;
        this.tolerance = tolerance;
    }

    public PresenceStatus statusIn(List<Workday> workdays) {
        return workdays.stream().filter(workday -> workday.openStay().isPresent()).findFirst()
                .map(this::statusWhileInside)
                .orElseGet(() -> statusWhileOutside(workdays));
    }

    private PresenceStatus statusWhileInside(Workday workday) {
        return workday.lastShiftEnd().filter(end -> workday.observedAt().isAfter(end.plus(tolerance))).isPresent() ? PENDING_CLOCK_OUT : PRESENT;
    }

    private PresenceStatus statusWhileOutside(List<Workday> workdays) {
        return currentShiftStatus(workdays)
                .or(() -> lastFinishedShiftStatus(workdays))
                .orElse(OFF_DUTY);
    }

    private Optional<PresenceStatus> currentShiftStatus(List<Workday> workdays) {
        return workdays.stream()
                .flatMap(workday -> workday.shifts().stream()
                        .filter(shift -> isCurrent(shift, workday.observedAt()))
                        .map(shift -> statusDuring(shift, workday)))
                .findFirst();
    }

    private Optional<PresenceStatus> lastFinishedShiftStatus(List<Workday> workdays) {
        return workdays.stream()
                .flatMap(workday -> workday.finishedShifts().stream()
                        .filter(shift -> endedToday(shift, workday.observedAt()))
                        .map(shift -> new FinishedShift(shift.end(), workday.staysDuring(shift).isEmpty())))
                .max(Comparator.comparing(FinishedShift::end))
                .map(shift -> shift.missed() ? ABSENT : OFF_DUTY);
    }

    private PresenceStatus statusDuring(ExpectedShift shift, Workday workday) {
        List<Stay> stays = workday.staysDuring(shift);
        if (stays.isEmpty()) return workday.observedAt().isAfter(shift.start().plus(tolerance)) ? LATE : OFF_DUTY;
        return stays.getLast().exit().orElseThrow().isBefore(shift.end().minus(tolerance)) ? ABSENT : OFF_DUTY;
    }

    private boolean isCurrent(ExpectedShift shift, Instant now) {
        return !shift.start().isAfter(now) && shift.end().isAfter(now);
    }

    private boolean endedToday(ExpectedShift shift, Instant now) {
        return LocalDate.ofInstant(shift.end(), zone).equals(LocalDate.ofInstant(now, zone));
    }

    private record FinishedShift(Instant end, boolean missed) {
    }
}
