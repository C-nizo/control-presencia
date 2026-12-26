package software.ulpgc.presence.architecture.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

public record Workdays(Set<DayOfWeek> days) {
    public Workdays {
        if (days.isEmpty()) throw new IllegalArgumentException("At least one workday is required");
        days = Set.copyOf(days);
    }

    public static Workdays between(DayOfWeek first, DayOfWeek last) {
        return new Workdays(EnumSet.range(first, last));
    }

    public boolean include(LocalDate date) {
        return days.contains(date.getDayOfWeek());
    }
}
