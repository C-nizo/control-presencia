package software.ulpgc.presence.architecture.model;

import java.util.UUID;

public record TrackingEventId(String value) {
    public static TrackingEventId random() {
        return new TrackingEventId(UUID.randomUUID().toString());
    }
}
