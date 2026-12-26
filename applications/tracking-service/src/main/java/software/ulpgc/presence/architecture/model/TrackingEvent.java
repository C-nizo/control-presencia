package software.ulpgc.presence.architecture.model;

public record TrackingEvent(TrackingEventId id, int sequence, Clocking clocking) {
}
