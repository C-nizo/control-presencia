package software.ulpgc.presence.architecture.model;

import java.util.ArrayList;
import java.util.List;

public record EmployeeTrack(String employeeId, List<TrackingEvent> events) {
    public boolean isInside() {
        return !events.isEmpty() && events.getLast().clocking().type() == Clocking.Type.IN;
    }

    public EmployeeTrack with(TrackingEvent event) {
        List<TrackingEvent> updated = new ArrayList<>(events);
        updated.add(event);
        return new EmployeeTrack(employeeId, List.copyOf(updated));
    }

    public boolean hasRecordedSince(EmployeeTrack before, Clocking clocking) {
        return events.stream().skip(before.events.size()).anyMatch(event -> event.clocking().equals(clocking));
    }
}
