package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ShiftType;

import java.util.List;

public record HolidayCalendar(List<Holiday> holidays) {
    public HolidayCalendar {
        holidays = List.copyOf(holidays);
    }

    public static HolidayCalendar empty() {
        return new HolidayCalendar(List.of());
    }

    public boolean keeps(ExpectedShift shift, NamedSchedule schedule) {
        return schedule.worksOnHolidays() || shift.type() == ShiftType.GUARD || !hasHolidayOn(shift);
    }

    private boolean hasHolidayOn(ExpectedShift shift) {
        return holidays.stream().map(Holiday::date).anyMatch(shift.date()::equals);
    }
}
