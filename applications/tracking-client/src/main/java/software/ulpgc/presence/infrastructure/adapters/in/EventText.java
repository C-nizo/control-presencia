package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

class EventText {
    private static final Locale SPANISH = Locale.of("es", "ES");
    private final DateTimeFormatter time;
    private final DateTimeFormatter day;

    EventText(ZoneId zone) {
        this.time = DateTimeFormatter.ofPattern("HH:mm", SPANISH).withZone(zone);
        this.day = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", SPANISH).withZone(zone);
    }

    String lastEventOf(EmployeeTrack track) {
        return track.lastEvent().map(this::describe).orElse("Todavía no hay ningún fichaje.");
    }

    String registered(TrackingEvent event) {
        return nameOf(event) + " registrada a las " + time.format(event.ts()) + ".";
    }

    private String describe(TrackingEvent event) {
        return "Último fichaje: " + nameOf(event).toLowerCase() + " el " + day.format(event.ts()) + " a las " + time.format(event.ts())
                + ", edificio " + event.building().value() + ".";
    }

    private String nameOf(TrackingEvent event) {
        return event.type() == TrackingEvent.Type.IN ? "Entrada" : "Salida";
    }
}
