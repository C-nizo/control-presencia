package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.*;

import java.util.List;

public interface PresenceSerializer {
    String serialize(PresenceStatus status, boolean complete);
    String serialize(PresenceReport report, Justifications justifications, boolean complete);
    String serializeIncidents(List<Incident> incidents, Justifications justifications, boolean complete);
    String serialize(Justification justification);
    String serializeEvents(List<TrackingEvent> events, boolean complete);
}
