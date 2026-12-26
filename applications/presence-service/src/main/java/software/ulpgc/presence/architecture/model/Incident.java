package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public record Incident(IncidentType type, LocalDate date, Instant start, Duration duration) {
}
