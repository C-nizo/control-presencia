package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record Clocking(EmployeeId employee, BuildingId building, Instant ts, Type type, Origin origin) {
    public boolean isEntry() {
        return type == Type.IN;
    }

    public enum Type {
        IN, OUT
    }

    public enum Origin {
        DEVICE, MANUAL
    }
}
