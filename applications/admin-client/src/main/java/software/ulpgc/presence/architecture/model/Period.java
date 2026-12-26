package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;
import java.util.Optional;

public record Period(LocalDate from, Optional<LocalDate> to) {
}
