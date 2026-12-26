package software.ulpgc.presence.architecture.model;

import java.util.Optional;

public record EmployeeId(String value) {
    private static final String FORMAT = "[A-Z0-9-]{2,20}";

    public static Optional<EmployeeId> parse(String text) {
        return Optional.of(text.strip().toUpperCase())
                .filter(value -> value.matches(FORMAT))
                .map(EmployeeId::new);
    }
}
