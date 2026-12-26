package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.domain.EmployeeTrack;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.EventSerializer;
import software.ulpgc.presence.architecture.ports.out.TrackSerializer;

import java.util.List;
import java.util.Map;

public class JsonEventSerializer implements EventSerializer, TrackSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(TrackingEvent event) {
        return gson.toJson(EventView.of(event));
    }

    @Override
    public String serialize(List<TrackingEvent> events) {
        return gson.toJson(Map.of("events", events.stream().map(EventView::of).toList()));
    }

    @Override
    public String serialize(EmployeeTrack track) {
        return gson.toJson(new TrackView(track.isInside(), track.lastEvent().map(EventView::of).orElse(null)));
    }

    private record TrackView(boolean inside, EventView lastEvent) {
    }

    private record EventView(String id, String employeeId, String buildingId, int sequence, String ts, String type, String origin) {
        static EventView of(TrackingEvent event) {
            Clocking clocking = event.clocking();
            return new EventView(
                    event.id().value(),
                    clocking.employee().value(),
                    clocking.building().value(),
                    event.sequence(),
                    clocking.ts().toString(),
                    clocking.type().name(),
                    clocking.origin().name()
            );
        }
    }
}
