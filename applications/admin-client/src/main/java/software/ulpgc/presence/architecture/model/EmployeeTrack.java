package software.ulpgc.presence.architecture.model;

import java.util.List;
import java.util.stream.Stream;

public record EmployeeTrack(String employeeId, List<TrackingEvent> events) {
    public boolean isInside() {
        return !events.isEmpty() && events.getLast().clocking().type() == Clocking.Type.IN;
    }

    public EmployeeTrack with(TrackingEvent event) {
        return new EmployeeTrack(employeeId, Stream.concat(events.stream(), Stream.of(event)).toList());
    }

    public boolean hasRecordedSince(EmployeeTrack before, Clocking clocking) {
        return events.stream().skip(before.events.size()).anyMatch(event -> event.clocking().equals(clocking));
    }
}
