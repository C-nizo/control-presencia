package software.ulpgc.presence.architecture.model;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record EventHistory(EmployeeId employee, List<TrackingEvent> events) {
    public EventHistory {
        if (!events.stream().map(TrackingEvent::employee).allMatch(employee::equals)) throw new IllegalArgumentException("Events belong to another employee");
        events = events.stream().sorted(Comparator.comparingInt(TrackingEvent::sequence)).toList();
    }

    public static EventHistory of(EmployeeId employee) {
        return new EventHistory(employee, List.of());
    }

    public EventHistory with(TrackingEvent event) {
        return contains(event.id()) ? this : new EventHistory(employee, Stream.concat(events.stream(), Stream.of(event)).toList());
    }

    public boolean isComplete() {
        return consecutiveEvents().size() == events.size();
    }

    public List<Stay> stays() {
        List<TrackingEvent> consecutive = consecutiveEvents();
        return IntStream.range(0, consecutive.size())
                .filter(index -> consecutive.get(index).type() == TrackingEvent.Type.IN)
                .mapToObj(index -> new Stay(consecutive.get(index).ts(), exitAfter(index, consecutive)))
                .toList();
    }

    private Optional<Instant> exitAfter(int index, List<TrackingEvent> consecutive) {
        return consecutive.stream().skip(index + 1).findFirst().map(TrackingEvent::ts);
    }

    private List<TrackingEvent> consecutiveEvents() {
        return IntStream.range(0, events.size())
                .takeWhile(index -> events.get(index).sequence() == index + 1)
                .mapToObj(events::get)
                .toList();
    }

    private boolean contains(TrackingEventId id) {
        return events.stream().map(TrackingEvent::id).anyMatch(id::equals);
    }
}
