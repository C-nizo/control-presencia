package software.ulpgc.presence.architecture.model;

import java.time.Instant;

public record Justification(EmployeeId employee, Incident incident, String reason, Instant ts) {
    private static final int MAXIMUM_LENGTH = 200;

    public Justification {
        reason = reason.strip();
        if (reason.isEmpty() || reason.length() > MAXIMUM_LENGTH) throw new IllegalArgumentException("Invalid reason");
    }
}
