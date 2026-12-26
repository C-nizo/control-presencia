package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.ClockingAttempt;
import software.ulpgc.presence.architecture.model.ClockingCheck;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.in.ClockingInteraction;
import software.ulpgc.presence.architecture.ports.out.TrackingService;

import java.util.concurrent.CompletableFuture;

public class ClockingOperation implements ClockingInteraction {
    private final TrackingService service;
    private final BuildingId building;

    public ClockingOperation(TrackingService service, BuildingId building) {
        this.service = service;
        this.building = building;
    }

    @Override
    public CompletableFuture<EmployeeTrack> identify(String employeeId) {
        return EmployeeId.parse(employeeId)
                .map(service::findTrack)
                .orElseGet(() -> CompletableFuture.failedFuture(new ServiceException(Failure.INVALID_EMPLOYEE_ID)));
    }

    @Override
    public CompletableFuture<EmployeeTrack> clock(EmployeeTrack track, TrackingEvent.Type type) {
        return service.record(track.employee(), building, type).thenApply(track::with);
    }

    @Override
    public CompletableFuture<ClockingCheck> verify(EmployeeTrack before, TrackingEvent.Type type) {
        ClockingAttempt attempt = new ClockingAttempt(before, building, type);
        return service.findTrack(before.employee()).thenApply(after -> new ClockingCheck(after, attempt.isRecordedIn(after)));
    }
}
