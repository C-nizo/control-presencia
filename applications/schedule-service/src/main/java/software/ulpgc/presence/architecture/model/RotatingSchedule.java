package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public record RotatingSchedule(LocalDate cycleStart, List<CycleDay> cycle) implements Schedule {
    public RotatingSchedule {
        if (cycle.stream().allMatch(CycleDay::isRest)) throw new IllegalArgumentException("A cycle needs at least one shift");
        if (new RepeatedSlots(cycle.stream().map(CycleDay::slots).toList()).overlap()) throw new IllegalArgumentException("Shifts overlap");
        cycle = List.copyOf(cycle);
    }

    public static Builder startingOn(LocalDate cycleStart) {
        return new Builder(cycleStart);
    }

    @Override
    public List<Shift> shiftsOn(LocalDate date) {
        return date.isBefore(cycleStart) ? List.of() : cycleDayOn(date).shifts();
    }

    private CycleDay cycleDayOn(LocalDate date) {
        return cycle.get((int) (ChronoUnit.DAYS.between(cycleStart, date) % cycle.size()));
    }

    public static class Builder {
        private final LocalDate cycleStart;
        private final List<CycleDay> cycle = new ArrayList<>();

        private Builder(LocalDate cycleStart) {
            this.cycleStart = cycleStart;
        }

        public Builder shift(TimeSlot slot) {
            return add(CycleDay.with(Shift.regular(slot)));
        }

        public Builder guard(TimeSlot slot) {
            return add(CycleDay.with(Shift.guard(slot)));
        }

        public Builder rest() {
            return add(CycleDay.rest());
        }

        public RotatingSchedule build() {
            return new RotatingSchedule(cycleStart, cycle);
        }

        private Builder add(CycleDay day) {
            cycle.add(day);
            return this;
        }
    }
}
