package software.ulpgc.presence.architecture.model;

import java.util.List;

public record CycleDay(List<Shift> shifts) {
    public CycleDay {
        if (shifts.size() > 1) throw new IllegalArgumentException("A cycle day has one shift at most");
        shifts = List.copyOf(shifts);
    }

    public static CycleDay with(Shift shift) {
        return new CycleDay(List.of(shift));
    }

    public static CycleDay rest() {
        return new CycleDay(List.of());
    }

    public boolean isRest() {
        return shifts.isEmpty();
    }

    List<TimeSlot> slots() {
        return shifts.stream().map(Shift::slot).toList();
    }
}
