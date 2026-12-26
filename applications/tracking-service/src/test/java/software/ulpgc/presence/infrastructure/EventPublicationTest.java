package software.ulpgc.presence.infrastructure;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.presence.architecture.domain.PendingEventPublisher;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.PublishingTimer;
import software.ulpgc.presence.infrastructure.adapters.out.ActiveMqEventPublisher;
import software.ulpgc.presence.infrastructure.adapters.out.JsonEventSerializer;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EventPublicationTest {
    private static final String QUEUE = "tracking.events";
    private static final Instant MORNING = Instant.parse("2027-01-04T08:00:00Z");
    private final JsonEventSerializer serializer = new JsonEventSerializer();
    private final TrackingEvent entry = event(1, Clocking.Type.IN);
    private final TrackingEvent exit = event(2, Clocking.Type.OUT);
    @TempDir
    private Path directory;
    private TestBroker broker;
    private EventStore events;

    @BeforeEach
    void startBroker() throws Exception {
        broker = new TestBroker(directory.resolve("broker")).start();
        events = openStore();
    }

    @AfterEach
    void stopBroker() throws Exception {
        broker.close();
    }

    @Test
    void publishedEventsSurviveARestartOfTheBroker() throws Exception {
        events.add(entry);
        publisherOf(events).publishAll();
        assertEquals(List.of(), events.findPending());
        broker.stop();
        broker.start();
        assertEquals(Optional.of(serializer.serialize(entry)), broker.receive(QUEUE));
        assertEquals(Optional.empty(), broker.receive(QUEUE));
    }

    @Test
    void eventsRemainPendingWhileTheBrokerIsDownEvenIfTheServiceRestarts() throws Exception {
        broker.stop();
        events.add(entry);
        events.add(exit);
        assertThrows(RuntimeException.class, publisherOf(events)::publishAll);
        EventStore reopened = openStore();
        assertEquals(List.of(entry, exit), reopened.findPending());
        broker.start();
        publisherOf(reopened).publishAll();
        assertEquals(Optional.of(serializer.serialize(entry)), broker.receive(QUEUE));
        assertEquals(Optional.of(serializer.serialize(exit)), broker.receive(QUEUE));
        assertEquals(List.of(), reopened.findPending());
    }

    @Test
    void theTimerPublishesPendingEventsWhenTheBrokerRecovers() throws Exception {
        broker.stop();
        events.add(entry);
        try (PublishingTimer timer = new PublishingTimer(publisherOf(events), Duration.ofMillis(50))) {
            timer.start();
            Thread.sleep(300);
            assertEquals(List.of(entry), events.findPending());
            broker.start();
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
                while (!events.findPending().isEmpty()) Thread.sleep(20);
            });
        }
        assertEquals(Optional.of(serializer.serialize(entry)), broker.receive(QUEUE));
        assertEquals(Optional.empty(), broker.receive(QUEUE));
    }

    private EventStore openStore() {
        return SqliteEventStore.at(directory.resolve("tracking.db"));
    }

    private PendingEventPublisher publisherOf(EventStore store) {
        return new PendingEventPublisher(store, new ActiveMqEventPublisher(broker.url(), null, null, serializer));
    }

    private static TrackingEvent event(int sequence, Clocking.Type type) {
        Clocking clocking = new Clocking(new EmployeeId("U101"), new BuildingId("A20"), MORNING.plusSeconds(sequence), type, Clocking.Origin.DEVICE);
        return new TrackingEvent(TrackingEventId.random(), sequence, clocking);
    }
}
