package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EventStore;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EventStoreTest {
    @TempDir
    static Path directory;
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final Instant MORNING = Instant.parse("2027-01-04T08:00:00.123456Z");
    private static int databases = 0;
    private final TrackingEvent entry = event(EMPLOYEE, 1, Clocking.Type.IN);
    private final TrackingEvent exit = event(EMPLOYEE, 2, Clocking.Type.OUT);

    static Stream<EventStore> stores() {
        return Stream.of(new InMemoryEventStore(), SqliteEventStore.at(newDatabase()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void keepsTheHistoryOfEachEmployee(EventStore store) {
        store.add(entry);
        store.add(event(new EmployeeId("U102"), 1, Clocking.Type.IN));
        store.add(exit);
        assertEquals(List.of(entry, exit), store.findOf(EMPLOYEE));
        assertEquals(Optional.of(exit), store.findLastOf(EMPLOYEE));
        assertEquals(Optional.empty(), store.findLastOf(new EmployeeId("U999")));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void rejectsARepeatedSequenceWithoutLeavingItPending(EventStore store) {
        assertTrue(store.add(entry));
        assertFalse(store.add(event(EMPLOYEE, 1, Clocking.Type.IN)));
        assertEquals(List.of(entry), store.findOf(EMPLOYEE));
        assertEquals(List.of(entry), store.findPending());
    }

    @ParameterizedTest
    @MethodSource("stores")
    void keepsPublishedEventsInTheHistory(EventStore store) {
        store.add(entry);
        store.add(exit);
        store.markPublished(entry.id());
        store.markPublished(entry.id());
        assertEquals(List.of(exit), store.findPending());
        assertEquals(List.of(entry, exit), store.findOf(EMPLOYEE));
    }

    @Test
    void acceptsOneOfManySimultaneousEventsFromSeveralInstances() throws Exception {
        Path database = newDatabase();
        List<Callable<Boolean>> additions = IntStream.range(0, 8)
                .mapToObj(i -> SqliteEventStore.at(database))
                .<Callable<Boolean>>map(store -> () -> store.add(event(EMPLOYEE, 1, Clocking.Type.IN)))
                .toList();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            int accepted = 0;
            for (Future<Boolean> addition : executor.invokeAll(additions)) if (addition.get()) accepted++;
            assertEquals(1, accepted);
        }
        assertEquals(1, SqliteEventStore.at(database).findPending().size());
    }

    @Test
    void sqliteKeepsEventsAndPendingOnesAfterReopeningTheDatabase() {
        Path database = newDatabase();
        SqliteEventStore.at(database).add(entry);
        SqliteEventStore reopened = SqliteEventStore.at(database);
        assertEquals(List.of(entry), reopened.findOf(EMPLOYEE));
        assertEquals(List.of(entry), reopened.findPending());
    }

    private static TrackingEvent event(EmployeeId employee, int sequence, Clocking.Type type) {
        Clocking clocking = new Clocking(employee, new BuildingId("A20"), MORNING.plusSeconds(sequence), type, Clocking.Origin.DEVICE);
        return new TrackingEvent(TrackingEventId.random(), sequence, clocking);
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("tracking.db");
    }
}
