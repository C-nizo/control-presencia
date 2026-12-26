package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.util.List;

public interface EventSerializer {
    String serialize(TrackingEvent event);
    String serialize(List<TrackingEvent> events);
}
