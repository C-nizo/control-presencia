package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.util.concurrent.CompletableFuture;

public interface TrackingService {
    CompletableFuture<EmployeeTrack> findTrack(String employeeId);
    CompletableFuture<TrackingEvent> record(String employeeId, Clocking clocking);
}
