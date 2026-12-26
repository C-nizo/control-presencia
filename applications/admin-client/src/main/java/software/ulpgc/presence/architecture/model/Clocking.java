package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record Clocking(String buildingId, Instant ts, Type type, Origin origin) {
    public enum Type {
        IN, OUT
    }

    public enum Origin {
        DEVICE, MANUAL
    }

    public static Clocking manual(String buildingId, Instant ts, Type type) {
        return new Clocking(buildingId, ts, type, Origin.MANUAL);
    }
}
