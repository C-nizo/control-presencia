package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.List;

public interface Schedule {
    List<Shift> shiftsOn(LocalDate date);
}
