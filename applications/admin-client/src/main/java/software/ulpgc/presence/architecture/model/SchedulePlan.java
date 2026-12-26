package software.ulpgc.presence.architecture.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

public sealed interface SchedulePlan {
    record Continuous(List<DayOfWeek> workdays, TimeSlot slot) implements SchedulePlan {
    }

    record Split(List<DayOfWeek> workdays, List<TimeSlot> slots) implements SchedulePlan {
    }

    record Rotating(LocalDate cycleStart, List<CycleDay> cycle) implements SchedulePlan {
    }
}
