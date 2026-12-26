package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

public record TimeSlot(LocalTime start, LocalTime end) {
    private static final Duration DAY = Duration.ofDays(1);

    public static TimeSlot between(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }

    public boolean endsNextDay() {
        return !end.isAfter(start);
    }

    public LocalDate endDateFrom(LocalDate startDate) {
        return endsNextDay() ? startDate.plusDays(1) : startDate;
    }

    public Duration duration() {
        Duration difference = Duration.between(start, end);
        return endsNextDay() ? difference.plus(DAY) : difference;
    }
}
