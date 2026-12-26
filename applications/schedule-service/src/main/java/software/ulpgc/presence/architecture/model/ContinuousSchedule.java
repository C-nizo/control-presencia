package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.List;

public record ContinuousSchedule(Workdays workdays, TimeSlot slot) implements Schedule {
    @Override
    public List<Shift> shiftsOn(LocalDate date) {
        return workdays.include(date) ? List.of(Shift.regular(slot)) : List.of();
    }
}
