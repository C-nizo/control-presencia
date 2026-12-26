package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.out.InMemoryEventStore;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PendingEventPublisherTest {
    private final InMemoryEventStore events = new InMemoryEventStore();
    private final List<TrackingEvent> published = new ArrayList<>();
    private final TrackingEvent first = eventOf("U101");
    private final TrackingEvent second = eventOf("U102");

    @BeforeEach
    void addEvents() {
        events.add(first);
        events.add(second);
    }

    @Test
    void publishesEachPendingEventOnce() {
        PendingEventPublisher publisher = new PendingEventPublisher(events, published::add);
        publisher.publishAll();
        publisher.publishAll();
        assertEquals(List.of(first, second), published);
    }

    @Test
    void keepsPendingTheEventsThatCouldNotBePublished() {
        PendingEventPublisher failing = new PendingEventPublisher(events, event -> {
            if (event.equals(second)) throw new IllegalStateException("Broker unavailable");
            published.add(event);
        });
        assertThrows(IllegalStateException.class, failing::publishAll);
        assertEquals(List.of(second), events.findPending());
        new PendingEventPublisher(events, published::add).publishAll();
        assertEquals(List.of(first, second), published);
    }

    @Test
    void publishesAgainAnEventWhoseConfirmationWasLost() {
        EventStore interrupted = new InMemoryEventStore() {
            @Override
            public synchronized void markPublished(TrackingEventId id) {
                throw new IllegalStateException("Service interrupted");
            }
        };
        interrupted.add(first);
        PendingEventPublisher publisher = new PendingEventPublisher(interrupted, published::add);
        assertThrows(IllegalStateException.class, publisher::publishAll);
        assertThrows(IllegalStateException.class, publisher::publishAll);
        assertEquals(List.of(first, first), published);
    }

    private static TrackingEvent eventOf(String employee) {
        Clocking clocking = new Clocking(new EmployeeId(employee), new BuildingId("A20"), Instant.EPOCH, Clocking.Type.IN, Clocking.Origin.DEVICE);
        return new TrackingEvent(TrackingEventId.random(), 1, clocking);
    }
}
