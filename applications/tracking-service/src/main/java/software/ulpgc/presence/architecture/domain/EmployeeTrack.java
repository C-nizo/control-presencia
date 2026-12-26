package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.model.TrackingEventId;

import java.util.Optional;

public record EmployeeTrack(Optional<TrackingEvent> lastEvent) {
    public boolean isInside() {
        return lastEvent.map(TrackingEvent::clocking).map(Clocking::isEntry).orElse(false);
    }

    public TrackingEvent next(Clocking clocking) {
        requireAlternation(clocking);
        requireOrder(clocking);
        return new TrackingEvent(TrackingEventId.random(), nextSequence(), clocking);
    }

    private void requireAlternation(Clocking clocking) {
        if (clocking.isEntry() && isInside()) throw new OperationException(Failure.DUPLICATE_CLOCK_IN);
        if (!clocking.isEntry() && !isInside()) throw new OperationException(Failure.CLOCK_OUT_WITHOUT_CLOCK_IN);
    }

    private void requireOrder(Clocking clocking) {
        boolean isLater = lastEvent.map(event -> clocking.ts().isAfter(event.clocking().ts())).orElse(true);
        if (!isLater) throw new OperationException(Failure.EVENT_OUT_OF_ORDER);
    }

    private int nextSequence() {
        return lastEvent.map(TrackingEvent::sequence).orElse(0) + 1;
    }
}
