package software.ulpgc.presence.architecture.model;

import java.util.UUID;

public record AssignmentId(String value) {
    public static AssignmentId random() {
        return new AssignmentId(UUID.randomUUID().toString());
    }
}
