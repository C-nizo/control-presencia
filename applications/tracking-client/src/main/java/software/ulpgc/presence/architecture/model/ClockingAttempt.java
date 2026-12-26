package software.ulpgc.presence.architecture.model;

public record ClockingAttempt(EmployeeTrack before, BuildingId building, TrackingEvent.Type type) {
    public boolean isRecordedIn(EmployeeTrack after) {
        return after.lastSequence() > before.lastSequence() && after.lastEvent().filter(this::matches).isPresent();
    }

    private boolean matches(TrackingEvent event) {
        return event.type() == type && event.building().equals(building);
    }
}
