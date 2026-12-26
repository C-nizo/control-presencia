package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.EventPublisher;
import software.ulpgc.presence.architecture.ports.out.EventStore;

public class PendingEventPublisher {
    private final EventStore events;
    private final EventPublisher publisher;

    public PendingEventPublisher(EventStore events, EventPublisher publisher) {
        this.events = events;
        this.publisher = publisher;
    }

    public void publishAll() {
        events.findPending().forEach(this::publish);
    }

    private void publish(TrackingEvent event) {
        publisher.publish(event);
        events.markPublished(event.id());
    }
}
