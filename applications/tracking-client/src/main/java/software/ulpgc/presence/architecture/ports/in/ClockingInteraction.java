package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.model.ClockingCheck;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.util.concurrent.CompletableFuture;

public interface ClockingInteraction {
    CompletableFuture<EmployeeTrack> identify(String employeeId);
    CompletableFuture<EmployeeTrack> clock(EmployeeTrack track, TrackingEvent.Type type);
    CompletableFuture<ClockingCheck> verify(EmployeeTrack before, TrackingEvent.Type type);
}
