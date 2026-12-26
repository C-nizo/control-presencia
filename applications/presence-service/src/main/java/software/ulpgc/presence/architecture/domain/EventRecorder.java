package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.EventStore;

public class EventRecorder {
    private final EventStore events;

    public EventRecorder(EventStore events) {
        this.events = events;
    }

    public void record(TrackingEvent event) {
        if (!events.add(event) && !isAlreadyRecorded(event)) throw new OperationException(Failure.CONTRADICTORY_EVENT);
    }

    private boolean isAlreadyRecorded(TrackingEvent event) {
        return events.findHistoryOf(event.employee()).events().contains(event);
    }
}
