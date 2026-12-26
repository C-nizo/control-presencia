package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Stream;

public record Period(LocalDate start, LocalDate end) {
    public Period {
        if (end.isBefore(start)) throw new IllegalArgumentException("A period cannot end before it starts");
    }

    public static Period startingOn(LocalDate start) {
        return new Period(start, LocalDate.MAX);
    }

    public boolean isOpen() {
        return end.equals(LocalDate.MAX);
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && !date.isAfter(end);
    }

    public Period closedOn(LocalDate date) {
        if (!contains(date)) throw new IllegalArgumentException("A period can only be closed on one of its dates");
        return new Period(start, date);
    }

    public Optional<Period> intersectionWith(Period other) {
        LocalDate latestStart = start.isAfter(other.start) ? start : other.start;
        LocalDate earliestEnd = end.isBefore(other.end) ? end : other.end;
        return earliestEnd.isBefore(latestStart) ? Optional.empty() : Optional.of(new Period(latestStart, earliestEnd));
    }

    public boolean overlaps(Period other) {
        return intersectionWith(other).isPresent();
    }

    public Stream<LocalDate> dates() {
        return start.datesUntil(end.plusDays(1));
    }
}
