package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.List;

public record DayReport(LocalDate date, boolean finished, Hours hours, List<Incident> incidents) {
}
