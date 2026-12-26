package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.PresenceQuery;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.in.PresenceInteraction;

import java.awt.BorderLayout;
import java.util.List;

class EventSection extends ResultSection {
    private final DataTable<TrackingEvent> events = new DataTable<>("events", this::cellsOf, "Momento", "Tipo", "Edificio", "Origen");
    private final PresenceInteraction presence;
    private final PresenceText texts;

    EventSection(PresenceInteraction presence, PresenceText texts) {
        super("Registros", "event");
        this.presence = presence;
        this.texts = texts;
        add(cardOf(events), BorderLayout.CENTER);
    }

    @Override
    void show(PresenceQuery query) {
        load(presence.findEvents(query), events::showItems);
    }

    @Override
    void clear() {
        events.showItems(List.of());
    }

    private List<String> cellsOf(TrackingEvent event) {
        return List.of(
                texts.momentOf(event.ts()),
                event.type() == TrackingEvent.Type.IN ? "Entrada" : "Salida",
                event.buildingId(),
                event.origin() == TrackingEvent.Origin.MANUAL ? "Manual" : "Punto de fichaje"
        );
    }
}
