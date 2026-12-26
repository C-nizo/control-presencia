package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.EventRecorder;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EventStore;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EventStoreTest {
    @TempDir
    static Path directory;
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static int databases = 0;
    private final TrackingEvent entry = event("event-1", "U101", 1);
    private final TrackingEvent exit = event("event-2", "U101", 2);

    static Stream<EventStore> stores() {
        return Stream.of(new InMemoryEventStore(), new SqliteEventStore(SqliteDatabase.at(newDatabase())));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void ordersEventsAndSeparatesEmployees(EventStore store) {
        assertTrue(store.add(exit));
        assertTrue(store.add(event("event-3", "U102", 1)));
        assertTrue(store.add(entry));
        assertEquals(new EventHistory(EMPLOYEE, List.of(entry, exit)), store.findHistoryOf(EMPLOYEE));
        assertEquals(new EventHistory(new EmployeeId("U999"), List.of()), store.findHistoryOf(new EmployeeId("U999")));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void acceptsARepeatedEventWithoutStoringItTwice(EventStore store) {
        EventRecorder recorder = new EventRecorder(store);
        recorder.record(entry);
        assertDoesNotThrow(() -> recorder.record(entry));
        assertEquals(List.of(entry), store.findHistoryOf(EMPLOYEE).events());
    }

    @ParameterizedTest
    @MethodSource("stores")
    void rejectsEventsThatContradictTheHistory(EventStore store) {
        EventRecorder recorder = new EventRecorder(store);
        recorder.record(entry);
        assertContradictory(recorder, event("event-9", "U101", 1));
        assertContradictory(recorder, event("event-1", "U101", 2));
        assertEquals(List.of(entry), store.findHistoryOf(EMPLOYEE).events());
    }

    @Test
    void sqliteKeepsEventsAfterReopeningTheDatabase() {
        Path database = newDatabase();
        new SqliteEventStore(SqliteDatabase.at(database)).add(entry);
        assertEquals(List.of(entry), new SqliteEventStore(SqliteDatabase.at(database)).findHistoryOf(EMPLOYEE).events());
    }

    private void assertContradictory(EventRecorder recorder, TrackingEvent event) {
        assertEquals(Failure.CONTRADICTORY_EVENT, assertThrows(OperationException.class, () -> recorder.record(event)).failure());
    }

    private static TrackingEvent event(String id, String employee, int sequence) {
        Instant ts = Instant.parse("2027-01-04T08:00:00.123456Z").plusSeconds(sequence);
        return new TrackingEvent(new TrackingEventId(id), new EmployeeId(employee), new BuildingId("A20"), sequence, ts, TrackingEvent.Type.IN, TrackingEvent.Origin.DEVICE);
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("presence.db");
    }
}
