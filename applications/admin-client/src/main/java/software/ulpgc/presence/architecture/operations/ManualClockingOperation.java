package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.ClockingCheck;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.ports.in.ManualClockingInteraction;
import software.ulpgc.presence.architecture.ports.out.TrackingService;

import java.util.concurrent.CompletableFuture;

public class ManualClockingOperation implements ManualClockingInteraction {
    private final TrackingService service;

    public ManualClockingOperation(TrackingService service) {
        this.service = service;
    }

    @Override
    public CompletableFuture<EmployeeTrack> findTrack(DirectoryEntry employee) {
        return service.findTrack(employee.id());
    }

    @Override
    public CompletableFuture<EmployeeTrack> record(EmployeeTrack track, Clocking clocking) {
        return service.record(track.employeeId(), clocking).thenApply(track::with);
    }

    @Override
    public CompletableFuture<ClockingCheck> verify(EmployeeTrack before, Clocking clocking) {
        return service.findTrack(before.employeeId())
                .thenApply(after -> new ClockingCheck(after, after.hasRecordedSince(before, clocking)));
    }
}
