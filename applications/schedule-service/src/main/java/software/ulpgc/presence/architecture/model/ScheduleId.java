package software.ulpgc.presence.architecture.model;

import java.util.UUID;

public record ScheduleId(String value) {
    public static ScheduleId random() {
        return new ScheduleId(UUID.randomUUID().toString());
    }
}
