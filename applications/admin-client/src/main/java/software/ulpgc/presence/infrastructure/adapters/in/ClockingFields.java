package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.DirectoryEntry;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

class ClockingFields {
    private final Selector<DirectoryEntry> building = new Selector<>("building", entry -> entry.id() + " · " + entry.name());
    private final DateField date = new DateField("date");
    private final TimeField time = new TimeField("time", "");
    private final ZoneId zone;

    ClockingFields(ZoneId zone) {
        this.zone = zone;
    }

    Form addTo(Form form) {
        return form.field("Edificio", building).field("Fecha", date).field("Hora", time);
    }

    void showBuildings(List<DirectoryEntry> buildings) {
        building.showChoices(buildings);
    }

    Clocking clocking(Clocking.Type type) {
        Instant ts = date.date().atTime(time.time()).atZone(zone).toInstant();
        return Clocking.manual(building.required("Elige un edificio.").id(), ts, type);
    }
}
