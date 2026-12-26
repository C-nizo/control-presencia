package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public record SplitSchedule(Workdays workdays, List<TimeSlot> slots) implements Schedule {
    private static final int MINIMUM_SLOTS = 2;

    public SplitSchedule {
        if (slots.size() < MINIMUM_SLOTS) throw new IllegalArgumentException("A split schedule needs at least two time slots");
        if (new RepeatedSlots(List.of(slots)).overlap()) throw new IllegalArgumentException("Time slots overlap");
        slots = slots.stream().sorted(Comparator.comparing(TimeSlot::start)).toList();
    }

    @Override
    public List<Shift> shiftsOn(LocalDate date) {
        return workdays.include(date) ? slots.stream().map(Shift::regular).toList() : List.of();
    }
}
