package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.util.concurrent.CompletableFuture;

public interface TrackingService {
    CompletableFuture<EmployeeTrack> findTrack(EmployeeId employee);
    CompletableFuture<TrackingEvent> record(EmployeeId employee, BuildingId building, TrackingEvent.Type type);
}
