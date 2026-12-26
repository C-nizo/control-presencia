package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.model.TrackingEventId;
import software.ulpgc.presence.architecture.ports.out.EventStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryEventStore implements EventStore {
    private final List<TrackingEvent> events = new ArrayList<>();
    private final List<TrackingEvent> pending = new ArrayList<>();

    @Override
    public synchronized boolean add(TrackingEvent event) {
        boolean isRepeated = findOf(event.clocking().employee()).stream().anyMatch(other -> other.sequence() == event.sequence());
        return !isRepeated && events.add(event) && pending.add(event);
    }

    @Override
    public synchronized Optional<TrackingEvent> findLastOf(EmployeeId employee) {
        return findOf(employee).stream().reduce((first, second) -> second);
    }

    @Override
    public synchronized List<TrackingEvent> findOf(EmployeeId employee) {
        return events.stream().filter(event -> event.clocking().employee().equals(employee)).toList();
    }

    @Override
    public synchronized List<TrackingEvent> findPending() {
        return List.copyOf(pending);
    }

    @Override
    public synchronized void markPublished(TrackingEventId id) {
        pending.removeIf(event -> event.id().equals(id));
    }
}
