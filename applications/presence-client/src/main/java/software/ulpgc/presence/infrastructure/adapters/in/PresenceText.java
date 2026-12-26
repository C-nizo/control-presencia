package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.PresenceStatus;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

class PresenceText {
    static final String JUSTIFIED = "Justificada";
    static final String PENDING = "Sin justificar";
    private final DateTimeFormatter time;
    private final DateTimeFormatter moment;

    PresenceText(ZoneId zone) {
        this.time = DateTimeFormatter.ofPattern("HH:mm").withZone(zone);
        this.moment = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withZone(zone);
    }

    static String nameOf(PresenceStatus status) {
        return switch (status) {
            case PRESENT -> "Presente";
            case PENDING_CLOCK_OUT -> "Salida pendiente";
            case LATE -> "Con retraso";
            case ABSENT -> "Ausente";
            case OFF_DUTY -> "Fuera de turno";
        };
    }

    static String nameOf(Incident.Type type) {
        return switch (type) {
            case LATE_ARRIVAL -> "Retraso";
            case EARLY_DEPARTURE -> "Salida anticipada";
            case ABSENCE -> "Ausencia";
            case MISSING_CLOCK_OUT -> "Salida sin fichar";
            case UNPLANNED_WORK -> "Fuera de turno";
        };
    }

    static String situationOf(Incident incident) {
        return incident.isJustified() ? JUSTIFIED : PENDING;
    }

    static String textOf(Duration duration) {
        Duration size = duration.abs();
        String minutes = size.toMinutesPart() + " min";
        return (duration.isNegative() ? "−" : "") + (size.toHours() == 0 ? minutes : size.toHours() + " h " + minutes);
    }

    static String signed(Duration duration) {
        return (duration.isPositive() ? "+" : "") + textOf(duration);
    }

    String timeOf(Instant instant) {
        return time.format(instant);
    }

    String momentOf(Instant instant) {
        return moment.format(instant);
    }
}
