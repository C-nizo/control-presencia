package software.ulpgc.presence.architecture.model;

import java.util.Optional;

public record CycleDay(Type type, Optional<TimeSlot> slot) {
    public enum Type {
        REGULAR, GUARD, REST
    }

    public static CycleDay rest() {
        return new CycleDay(Type.REST, Optional.empty());
    }
}
