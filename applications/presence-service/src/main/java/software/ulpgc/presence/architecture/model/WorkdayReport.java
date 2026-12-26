package software.ulpgc.presence.architecture.model;

import java.util.List;

public record WorkdayReport(Workday workday, List<Incident> incidents) {
    public WorkdayReport {
        incidents = List.copyOf(incidents);
    }
}
