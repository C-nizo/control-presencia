package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.TrackingEvent;

public interface EventPublisher {
    void publish(TrackingEvent event);
}
