package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record TrackingEvent(TrackingEventId id, EmployeeId employee, BuildingId building, int sequence, Instant ts, Type type, Origin origin) {
    public TrackingEvent {
        if (sequence < 1) throw new IllegalArgumentException("The sequence starts at one");
    }

    public enum Type {
        IN, OUT
    }

    public enum Origin {
        DEVICE, MANUAL
    }
}
