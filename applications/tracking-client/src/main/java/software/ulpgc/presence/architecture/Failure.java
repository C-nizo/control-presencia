package software.ulpgc.presence.architecture;

import java.util.Arrays;

public enum Failure {
    INVALID_EMPLOYEE_ID,
    INVALID_REQUEST,
    EMPLOYEE_NOT_FOUND,
    EMPLOYEE_INACTIVE,
    BUILDING_NOT_FOUND,
    BUILDING_INACTIVE,
    DUPLICATE_CLOCK_IN,
    CLOCK_OUT_WITHOUT_CLOCK_IN,
    EVENT_OUT_OF_ORDER,
    TRACKING_CONFLICT,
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
