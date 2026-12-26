package software.ulpgc.presence.architecture.operations;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.in.AdminInteractions;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class OperationsTest {
    private static final Instant MORNING = Instant.parse("2027-01-04T08:00:00Z");
    private static final Clocking ENTRY = Clocking.manual("A20", MORNING, Clocking.Type.IN);
    private static final DirectoryEntry ADA = new DirectoryEntry("U101", "Ada Example", true);
    private final FakeServices services = new FakeServices();
    private AdminInteractions interactions;

    @BeforeEach
    void createInteractions() {
        interactions = services.interactions();
    }

    @Test
    void normalisesIdentifiersAndNames() {
        interactions.employees().add(" u101 ", " Ada Example ").join();
        assertEquals(List.of(ADA), interactions.employees().findAll().join());
    }

    @Test
    void offersOnlyActivePeopleForAssignments() {
        services.employees.entries.addAll(List.of(ADA, new DirectoryEntry("U102", "Bruno Example", false)));
        assertEquals(List.of(ADA), interactions.employees().findActive().join());
    }

    @Test
    void showsAssignmentsInOrderWithTheirScheduleName() {
        LocalDate day = LocalDate.of(2027, 1, 4);
        SchedulePlan plan = new SchedulePlan.Rotating(day, List.of(CycleDay.rest()));
        services.schedules.add(new SavedSchedule("s1", new Schedule("Office", false, plan)));
        services.schedules.add(new SavedSchedule("s2", new Schedule("Shop", false, plan)));
        services.assignments.add(new Assignment("a2", "s2", new Period(day.plusDays(7), Optional.empty())));
        services.assignments.add(new Assignment("a1", "s1", new Period(day, Optional.of(day.plusDays(6)))));
        assertEquals(List.of("Office", "Shop"), interactions.assignments().findOf(ADA).join().stream().map(AssignedSchedule::scheduleName).toList());
    }

    @Test
    void recognisesOnlyTheSameClockingAmongTheNewOnes() {
        EmployeeTrack before = new EmployeeTrack("U101", List.of());
        assertFalse(interactions.clockings().verify(before, ENTRY).join().recorded());
        services.events.add(new TrackingEvent(1, Clocking.manual("A20", MORNING.plusSeconds(60), Clocking.Type.IN)));
        assertFalse(interactions.clockings().verify(before, ENTRY).join().recorded());
        services.events.set(0, new TrackingEvent(1, ENTRY));
        assertTrue(interactions.clockings().verify(before, ENTRY).join().recorded());
        EmployeeTrack after = interactions.clockings().findTrack(ADA).join();
        assertFalse(interactions.clockings().verify(after, ENTRY).join().recorded());
    }
}
