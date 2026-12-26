package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class JustificationStoreTest {
    private static final Instant START = Instant.parse("2027-01-04T08:00:00Z");
    @TempDir
    static Path directory;
    private static int databases = 0;
    private final Justification late = justification("U101", 20, "Medical appointment");

    static Stream<JustificationStore> stores() {
        return Stream.of(new InMemoryJustificationStore(), new SqliteJustificationStore(SqliteDatabase.at(newDatabase())));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void separatesEmployees(JustificationStore store) {
        assertTrue(store.add(late));
        assertTrue(store.add(justification("U102", 20, "Traffic")));
        assertEquals(new Justifications(List.of(late)), store.findOf(new EmployeeId("U101")));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void keepsTheFirstReasonOfEachIncident(JustificationStore store) {
        store.add(late);
        assertFalse(store.add(justification("U101", 20, "Another reason")));
        assertEquals(List.of(late), store.findOf(new EmployeeId("U101")).all());
        assertTrue(store.add(justification("U101", 30, "A different incident")));
    }

    @Test
    void sqliteKeepsJustificationsAfterReopeningTheDatabase() {
        Path database = newDatabase();
        new SqliteJustificationStore(SqliteDatabase.at(database)).add(late);
        assertEquals(List.of(late), new SqliteJustificationStore(SqliteDatabase.at(database)).findOf(new EmployeeId("U101")).all());
    }

    private static Justification justification(String employee, int minutes, String reason) {
        Incident incident = new Incident(IncidentType.LATE_ARRIVAL, LocalDate.of(2027, 1, 4), START, Duration.ofMinutes(minutes));
        return new Justification(new EmployeeId(employee), incident, reason, START.plusSeconds(60));
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("presence.db");
    }
}
