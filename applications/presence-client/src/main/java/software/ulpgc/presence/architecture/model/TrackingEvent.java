package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record TrackingEvent(Instant ts, Type type, String buildingId, Origin origin) {
    public enum Type {
        IN, OUT
    }

    public enum Origin {
        DEVICE, MANUAL
    }
}
