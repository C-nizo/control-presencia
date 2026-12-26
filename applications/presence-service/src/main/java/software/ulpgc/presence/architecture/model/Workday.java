package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record Workday(LocalDate date, List<ExpectedShift> shifts, List<Stay> stays, Instant observedAt) {
    public Workday {
        shifts = shifts.stream().sorted(Comparator.comparing(ExpectedShift::start)).toList();
        stays = stays.stream().sorted(Comparator.comparing(Stay::entry)).toList();
    }

    public Duration expected() {
        return shifts.stream().map(ExpectedShift::duration).reduce(Duration.ZERO, Duration::plus);
    }

    public Duration worked() {
        return stays.stream().map(Stay::duration).reduce(Duration.ZERO, Duration::plus);
    }

    public Duration deviation() {
        return worked().minus(expected());
    }

    public boolean isFinished() {
        return finishedShifts().size() == shifts.size();
    }

    public boolean isInProgress() {
        return openStay().isPresent() && !shifts.isEmpty() || shifts.stream().anyMatch(shift -> shift.isInProgressAt(observedAt));
    }

    public List<ExpectedShift> finishedShifts() {
        return shifts.stream().filter(shift -> !shift.end().isAfter(observedAt)).toList();
    }

    public Optional<Instant> lastShiftEnd() {
        return shifts.stream().map(ExpectedShift::end).max(Comparator.naturalOrder());
    }

    public Optional<Stay> openStay() {
        return stays.stream().filter(Stay::isOpen).findFirst();
    }

    public List<Stay> staysDuring(ExpectedShift shift) {
        return stays.stream().filter(stay -> stay.overlaps(shift, observedAt)).toList();
    }

    public List<Stay> staysOutsideShifts() {
        return stays.stream()
                .filter(stay -> shifts.stream().noneMatch(shift -> stay.overlaps(shift, observedAt)))
                .toList();
    }
}
