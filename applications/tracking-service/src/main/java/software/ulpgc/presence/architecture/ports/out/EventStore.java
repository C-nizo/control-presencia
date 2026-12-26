package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.model.TrackingEventId;

import java.util.List;
import java.util.Optional;

public interface EventStore {
    boolean add(TrackingEvent event);
    Optional<TrackingEvent> findLastOf(EmployeeId employee);
    List<TrackingEvent> findOf(EmployeeId employee);
    List<TrackingEvent> findPending();
    void markPublished(TrackingEventId id);
}
