package software.ulpgc.presence.architecture;

import java.util.Arrays;

public enum Failure {
    INVALID_REQUEST,
    EMPLOYEE_NOT_FOUND,
    NO_ASSIGNED_SCHEDULE,
    DATE_OUT_OF_ASSIGNMENT,
    INCIDENT_NOT_FOUND,
    INCIDENT_ALREADY_JUSTIFIED,
    SERVICE_UNAVAILABLE,
    NO_RESPONSE,
    UNEXPECTED;

    public static Failure of(String name) {
        return Arrays.stream(values())
                .filter(failure -> failure.name().equals(name))
                .findFirst()
                .orElse(UNEXPECTED);
    }

    public boolean leavesDoubt() {
        return this == NO_RESPONSE || this == UNEXPECTED;
    }
}
