package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;

public record Period(LocalDate start, LocalDate end) {
    public Period {
        if (end.isBefore(start)) throw new IllegalArgumentException("A period cannot end before it starts");
    }

    public static Period around(LocalDate date) {
        return new Period(date, date).extended();
    }

    public Period extended() {
        return new Period(start.minusDays(1), end.plusDays(1));
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && !date.isAfter(end);
    }
}
