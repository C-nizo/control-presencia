package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.List;

public sealed interface Schedule permits ContinuousSchedule, SplitSchedule, RotatingSchedule {
    List<Shift> shiftsOn(LocalDate date);
}
