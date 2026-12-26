package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.TrackingService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class FakeTrackingService implements TrackingService {
    public static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final Instant START = Instant.parse("2027-01-04T08:00:00Z");
    private final List<TrackingEvent> events = new ArrayList<>();
    private Optional<Failure> rejection = Optional.empty();
    private Optional<Failure> queryFailure = Optional.empty();
    private boolean loseConfirmation = false;
    private int attempts = 0;

    @Override
    public synchronized CompletableFuture<EmployeeTrack> findTrack(EmployeeId employee) {
        if (queryFailure.isPresent()) return failed(queryFailure.get());
        if (!employee.equals(EMPLOYEE)) return failed(Failure.EMPLOYEE_NOT_FOUND);
        return CompletableFuture.completedFuture(new EmployeeTrack(employee, events.isEmpty() ? Optional.empty() : Optional.of(events.getLast())));
    }

    @Override
    public synchronized CompletableFuture<TrackingEvent> record(EmployeeId employee, BuildingId building, TrackingEvent.Type type) {
        attempts++;
        if (rejection.isPresent()) return failed(rejection.get());
        recordElsewhere(building, type);
        return loseConfirmation ? failed(Failure.NO_RESPONSE) : CompletableFuture.completedFuture(events.getLast());
    }

    public synchronized void recordElsewhere(BuildingId building, TrackingEvent.Type type) {
        events.add(new TrackingEvent(events.size() + 1, building, START.plusSeconds(3600L * events.size()), type));
    }

    public synchronized void reject(Failure failure) {
        rejection = Optional.of(failure);
    }

    public synchronized void failQueries(Failure failure) {
        queryFailure = Optional.of(failure);
    }

    public synchronized void loseConfirmation() {
        loseConfirmation = true;
    }

    public synchronized void recover() {
        rejection = Optional.empty();
        queryFailure = Optional.empty();
        loseConfirmation = false;
    }

    public synchronized int attempts() {
        return attempts;
    }

    public synchronized int recorded() {
        return events.size();
    }

    private static <T> CompletableFuture<T> failed(Failure failure) {
        return CompletableFuture.failedFuture(new ServiceException(failure));
    }
}
