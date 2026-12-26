package software.ulpgc.presence.architecture.model;

import java.util.List;

public record PresenceReport(Hours hours, List<DayReport> days) {
    public long justifiedIncidents() {
        return incidents().stream().filter(Incident::isJustified).count();
    }

    public long pendingIncidents() {
        return incidents().size() - justifiedIncidents();
    }

    private List<Incident> incidents() {
        return days.stream().flatMap(day -> day.incidents().stream()).toList();
    }
}
