package software.ulpgc.presence.architecture.model;

import java.util.Optional;

public record IncidentFilter(Optional<Incident.Type> type, Optional<Boolean> justified) {
    public static IncidentFilter none() {
        return new IncidentFilter(Optional.empty(), Optional.empty());
    }
}
