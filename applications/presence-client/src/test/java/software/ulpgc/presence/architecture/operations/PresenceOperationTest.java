package software.ulpgc.presence.architecture.operations;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.*;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class PresenceOperationTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 4);
    private static final Employee ADA = new Employee("U101", "Ada Example");
    private static final Incident LATE = new Incident(Incident.Type.LATE_ARRIVAL, DAY, Instant.parse("2027-01-04T08:00:00Z"), Duration.ofMinutes(20), Optional.empty());
    private final FakeServices services = new FakeServices();
    private final PresenceOperation presence = services.interaction();

    @Test
    void sortsEmployees() {
        Employee bruno = new Employee("U102", "Bruno Example");
        services.employees.addAll(List.of(bruno, ADA));
        assertEquals(List.of(ADA, bruno), presence.findEmployees().join());
    }

    @Test
    void justifiesAnIncidentOnlyOnce() {
        services.incidents.put("U101", new ArrayList<>(List.of(LATE)));
        presence.justify(ADA, LATE, " Medical appointment ").join();
        Incident justified = services.incidents.get("U101").getFirst();
        assertEquals(Optional.of(new Justification("Medical appointment", FakeServices.JUSTIFIED_AT)), justified.justification());
        CompletionException error = assertThrows(CompletionException.class, () -> presence.justify(ADA, justified, "Another reason").join());
        assertEquals(Failure.INCIDENT_ALREADY_JUSTIFIED, ServiceException.failureOf(error));
        assertEquals(List.of("justify U101 LATE_ARRIVAL Medical appointment"), services.requests);
    }

    @Test
    void countsJustifiedAndPendingIncidents() {
        Incident justified = new Incident(LATE.type(), DAY, LATE.start(), LATE.duration(), Optional.of(new Justification("Illness", LATE.start())));
        Hours hours = new Hours(Duration.ZERO, Duration.ZERO, Duration.ZERO);
        DayReport day = new DayReport(DAY, true, hours, List.of(LATE, justified, LATE));
        PresenceReport report = new PresenceReport(hours, List.of(day));
        assertEquals(2, report.pendingIncidents());
        assertEquals(1, report.justifiedIncidents());
    }

    @Test
    void definesPeriods() {
        assertEquals(new Period(DAY, DAY), Period.of(DAY));
        assertEquals(new Period(LocalDate.of(2026, 12, 29), DAY), Period.lastDays(7, DAY));
        assertEquals(new Period(LocalDate.of(2027, 1, 1), DAY), Period.monthOf(DAY));
        assertThrows(IllegalArgumentException.class, () -> new Period(DAY, DAY.minusDays(1)));
    }
}
