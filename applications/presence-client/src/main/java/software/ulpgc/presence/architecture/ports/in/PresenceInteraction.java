package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.model.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface PresenceInteraction {
    CompletableFuture<List<Employee>> findEmployees();
    CompletableFuture<Answer<PresenceStatus>> findStatus(Employee employee);
    CompletableFuture<Answer<PresenceReport>> findReport(PresenceQuery query);
    CompletableFuture<Answer<List<Incident>>> findIncidents(PresenceQuery query, IncidentFilter filter);
    CompletableFuture<Answer<List<TrackingEvent>>> findEvents(PresenceQuery query);
    CompletableFuture<Void> justify(Employee employee, Incident incident, String reason);
}
