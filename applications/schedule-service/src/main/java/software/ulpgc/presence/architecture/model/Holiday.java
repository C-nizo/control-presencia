package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;

public record Holiday(LocalDate date, String name) {
    private static final int MAXIMUM_LENGTH = 80;

    public Holiday {
        name = name.strip();
        if (name.isEmpty() || name.length() > MAXIMUM_LENGTH) throw new IllegalArgumentException("Invalid holiday name");
    }
}
