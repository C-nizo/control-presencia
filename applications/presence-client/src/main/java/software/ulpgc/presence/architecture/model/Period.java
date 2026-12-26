package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;

public record Period(LocalDate from, LocalDate to) {
    public Period {
        if (to.isBefore(from)) throw new IllegalArgumentException("A period cannot end before it starts");
    }

    public static Period of(LocalDate day) {
        return new Period(day, day);
    }

    public static Period lastDays(int days, LocalDate today) {
        return new Period(today.minusDays(days - 1), today);
    }

    public static Period monthOf(LocalDate today) {
        return new Period(today.withDayOfMonth(1), today);
    }
}
