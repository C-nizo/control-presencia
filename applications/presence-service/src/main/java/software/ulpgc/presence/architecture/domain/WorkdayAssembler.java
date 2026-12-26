package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.Stay;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static java.util.stream.Collectors.groupingBy;

public class WorkdayAssembler {
    private final ZoneId zone;

    public WorkdayAssembler(ZoneId zone) {
        this.zone = zone;
    }

    public List<Workday> assemble(Period period, List<ExpectedShift> shifts, List<Stay> stays, Instant now) {
        Map<LocalDate, List<ExpectedShift>> shiftsByDate = shifts.stream().collect(groupingBy(ExpectedShift::date));
        Map<LocalDate, List<Stay>> staysByDate = stays.stream().collect(groupingBy(stay -> dateOf(stay, shifts, now)));
        return Stream.concat(shiftsByDate.keySet().stream(), staysByDate.keySet().stream())
                .distinct()
                .filter(period::contains)
                .sorted()
                .map(date -> new Workday(date, shiftsByDate.getOrDefault(date, List.of()), staysByDate.getOrDefault(date, List.of()), now))
                .toList();
    }

    private LocalDate dateOf(Stay stay, List<ExpectedShift> shifts, Instant now) {
        return (stay.isOpen() ? firstDateOf(stay, shifts, now) : mainDateOf(stay, shifts, now))
                .orElseGet(() -> LocalDate.ofInstant(stay.entry(), zone));
    }

    private Optional<LocalDate> firstDateOf(Stay stay, List<ExpectedShift> shifts, Instant now) {
        return overlappedBy(stay, shifts, now).map(ExpectedShift::date).min(Comparator.naturalOrder());
    }

    private Optional<LocalDate> mainDateOf(Stay stay, List<ExpectedShift> shifts, Instant now) {
        Map<LocalDate, List<ExpectedShift>> overlapped = overlappedBy(stay, shifts, now).collect(groupingBy(ExpectedShift::date));
        Comparator<LocalDate> byOverlap = Comparator.comparing(date -> overlapOf(stay, overlapped.get(date), now));
        return overlapped.keySet().stream().max(byOverlap.thenComparing(Comparator.reverseOrder()));
    }

    private Stream<ExpectedShift> overlappedBy(Stay stay, List<ExpectedShift> shifts, Instant now) {
        return shifts.stream().filter(shift -> stay.overlaps(shift, now));
    }

    private Duration overlapOf(Stay stay, List<ExpectedShift> shifts, Instant now) {
        return shifts.stream().map(shift -> stay.overlapWith(shift, now)).reduce(Duration.ZERO, Duration::plus);
    }
}
