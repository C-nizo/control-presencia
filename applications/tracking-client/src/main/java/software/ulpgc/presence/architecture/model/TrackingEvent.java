package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record TrackingEvent(int sequence, BuildingId building, Instant ts, Type type) {
    public enum Type {
        IN, OUT
    }
}
