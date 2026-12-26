package software.ulpgc.presence.architecture.model;

import java.util.Optional;

public record EmployeeTrack(EmployeeId employee, Optional<TrackingEvent> lastEvent) {
    public boolean isInside() {
        return lastEvent.filter(event -> event.type() == TrackingEvent.Type.IN).isPresent();
    }

    public int lastSequence() {
        return lastEvent.map(TrackingEvent::sequence).orElse(0);
    }

    public EmployeeTrack with(TrackingEvent event) {
        return new EmployeeTrack(employee, Optional.of(event));
    }
}
