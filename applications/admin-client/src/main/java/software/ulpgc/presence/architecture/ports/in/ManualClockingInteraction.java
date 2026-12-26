package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.ClockingCheck;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.model.EmployeeTrack;

import java.util.concurrent.CompletableFuture;

public interface ManualClockingInteraction {
    CompletableFuture<EmployeeTrack> findTrack(DirectoryEntry employee);
    CompletableFuture<EmployeeTrack> record(EmployeeTrack track, Clocking clocking);
    CompletableFuture<ClockingCheck> verify(EmployeeTrack before, Clocking clocking);
}
