package software.ulpgc.presence.infrastructure;

import jakarta.jms.JMSContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.presence.architecture.domain.EventRecorder;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.operations.RecordEventOperation;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.ActiveMqEventSubscriber;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteDatabase;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.presence.architecture.Attendance.at;
import static software.ulpgc.presence.architecture.Attendance.stay;

class EventSubscriptionTest {
    private static final String QUEUE = "tracking.events";
    private static final String REJECTED_QUEUE = "tracking.events.rejected";
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final String FIRST_IN = message(1, "2027-01-04T08:00", "IN");
    private static final String FIRST_OUT = message(2, "2027-01-04T12:00", "OUT");
    private static final String SECOND_IN = message(3, "2027-01-04T13:00", "IN");
    private static final String SECOND_OUT = message(4, "2027-01-04T17:00", "OUT");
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
    void recordsEventsPublishedBeforeAndAfterSubscribing() throws Exception {
        broker.send(QUEUE, FIRST_IN);
        try (JMSContext ignored = subscribe(recording())) {
            broker.send(QUEUE, FIRST_OUT);
            awaitEvents(2);
        }
        assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00")), history().stays());
        assertEquals(new TrackingEvent(new TrackingEventId("event-1"), EMPLOYEE, new BuildingId("A20"), 1, at("2027-01-04T08:00"), TrackingEvent.Type.IN, TrackingEvent.Origin.DEVICE), history().events().getFirst());
        assertEquals(Optional.empty(), broker.receive(QUEUE));
    }

    @Test
    void countsRepeatedAndUnorderedEventsOnce() throws Exception {
        try (JMSContext ignored = subscribe(recording())) {
            for (String text : List.of(FIRST_OUT, SECOND_OUT, FIRST_OUT, FIRST_IN)) broker.send(QUEUE, text);
            awaitEvents(3);
            assertFalse(history().isComplete());
            assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00")), history().stays());
            for (String text : List.of(FIRST_IN, SECOND_IN, SECOND_OUT, SECOND_IN)) broker.send(QUEUE, text);
            awaitEvents(4);
        }
        assertEquals(Optional.empty(), broker.receive(QUEUE));
        assertEquals(Optional.empty(), broker.receive(REJECTED_QUEUE));
        assertTrue(history().isComplete());
        assertEquals(Duration.ofHours(8), history().stays().stream().map(Stay::duration).reduce(Duration.ZERO, Duration::plus));
    }

    @Test
    void countsOnceAnEventDeliveredAgainAfterRestartingTheService() throws Exception {
        broker.send(QUEUE, FIRST_IN);
        try (JMSContext ignored = subscribe(recording())) {
            awaitEvents(1);
        }
        broker.send(QUEUE, FIRST_IN);
        broker.send(QUEUE, FIRST_OUT);
        events = openStore();
        try (JMSContext ignored = subscribe(recording())) {
            awaitEvents(2);
        }
        assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00")), history().stays());
    }

    @Test
    void doesNotConfirmAnEventUntilItIsRecorded() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        Operation unstable = input -> {
            if (attempts.incrementAndGet() < 3) throw new IllegalStateException("Database unavailable");
            return recording().execute(input);
        };
        broker.send(QUEUE, FIRST_IN);
        try (JMSContext ignored = subscribe(unstable)) {
            awaitEvents(1);
        }
        assertEquals(3, attempts.get());
        assertEquals(Optional.empty(), broker.receive(QUEUE));
    }

    @Test
    void setsAsideInvalidAndContradictoryEventsWithoutBlockingTheRest() throws Exception {
        String contradictory = FIRST_IN.replace("event-1", "event-9");
        try (JMSContext ignored = subscribe(recording())) {
            for (String text : List.of("not an event", FIRST_IN, contradictory, FIRST_OUT)) broker.send(QUEUE, text);
            awaitEvents(2);
        }
        assertEquals(Optional.of("not an event"), broker.receive(REJECTED_QUEUE));
        assertEquals(Optional.of(contradictory), broker.receive(REJECTED_QUEUE));
        assertTrue(history().isComplete());
    }

    @Test
    void continuesAfterTheBrokerRestarts() throws Exception {
        try (JMSContext ignored = subscribe(recording())) {
            broker.send(QUEUE, FIRST_IN);
            awaitEvents(1);
            broker.stop();
            broker.start();
            broker.send(QUEUE, FIRST_OUT);
            awaitEvents(2);
        }
        assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00")), history().stays());
    }

    @Test
    void waitsForABrokerThatIsNotAvailableYet() throws Exception {
        broker.stop();
        Thread subscription = Thread.ofPlatform().daemon().start(() -> subscribe(recording()));
        Thread.sleep(300);
        assertTrue(subscription.isAlive());
        broker.start();
        broker.send(QUEUE, FIRST_IN);
        awaitEvents(1);
    }

    private Operation recording() {
        return new RecordEventOperation(new EventRecorder(events));
    }

    private JMSContext subscribe(Operation operation) {
        return new ActiveMqEventSubscriber("failover:(" + broker.url() + ")?maxReconnectDelay=200", null, null, operation).subscribe();
    }

    private EventStore openStore() {
        return new SqliteEventStore(SqliteDatabase.at(directory.resolve("presence.db")));
    }

    private EventHistory history() {
        return events.findHistoryOf(EMPLOYEE);
    }

    private void awaitEvents(int count) {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            while (history().events().size() < count) Thread.sleep(20);
        });
    }

    private static String message(int sequence, String ts, String type) {
        return """
                {"id":"event-%d","employeeId":"U101","buildingId":"A20","sequence":%d,"ts":"%s:00Z","type":"%s","origin":"DEVICE"}""".formatted(sequence, sequence, ts, type);
    }
}
