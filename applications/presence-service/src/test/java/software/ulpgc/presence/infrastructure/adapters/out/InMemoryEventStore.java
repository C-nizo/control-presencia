package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.EventStore;

import java.util.ArrayList;
import java.util.List;

public class InMemoryEventStore implements EventStore {
    private final List<TrackingEvent> events = new ArrayList<>();

    @Override
    public synchronized boolean add(TrackingEvent event) {
        return events.stream().noneMatch(other -> isSame(other, event)) && events.add(event);
    }

    @Override
    public synchronized EventHistory findHistoryOf(EmployeeId employee) {
        return new EventHistory(employee, events.stream().filter(event -> event.employee().equals(employee)).toList());
    }

    private boolean isSame(TrackingEvent one, TrackingEvent other) {
        return one.id().equals(other.id()) || one.employee().equals(other.employee()) && one.sequence() == other.sequence();
    }
}
