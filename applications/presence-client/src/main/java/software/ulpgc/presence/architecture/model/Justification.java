package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record Justification(String reason, Instant ts) {
}
