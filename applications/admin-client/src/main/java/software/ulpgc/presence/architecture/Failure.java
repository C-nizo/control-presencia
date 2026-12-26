package software.ulpgc.presence.architecture;

import java.util.Arrays;

public enum Failure {
    INVALID_REQUEST,
    EMPLOYEE_NOT_FOUND,
    EMPLOYEE_ALREADY_EXISTS,
    EMPLOYEE_INACTIVE,
    BUILDING_NOT_FOUND,
    BUILDING_ALREADY_EXISTS,
    BUILDING_INACTIVE,
    SCHEDULE_NOT_FOUND,
    ASSIGNMENT_NOT_FOUND,
    ASSIGNMENT_OVERLAP,
    ASSIGNMENT_CONFLICT,
    SHIFT_OVERLAP,
    DATE_OUT_OF_ASSIGNMENT,
    HOLIDAY_NOT_FOUND,
    HOLIDAY_ALREADY_EXISTS,
    DUPLICATE_CLOCK_IN,
    CLOCK_OUT_WITHOUT_CLOCK_IN,
    EVENT_OUT_OF_ORDER,
    EVENT_IN_FUTURE,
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
