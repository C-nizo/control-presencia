package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface PresenceService {
    CompletableFuture<Answer<PresenceStatus>> findStatus(String employeeId);
    CompletableFuture<Answer<PresenceReport>> findReport(String employeeId, Period period);
    CompletableFuture<Answer<List<Incident>>> findIncidents(String employeeId, Period period, IncidentFilter filter);
    CompletableFuture<Answer<List<TrackingEvent>>> findEvents(String employeeId, Period period);
    CompletableFuture<Void> justify(String employeeId, Incident incident, String reason);
}
