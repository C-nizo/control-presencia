package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.model.TrackingEvent.Origin;
import software.ulpgc.presence.architecture.model.TrackingEvent.Type;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.presence.architecture.Attendance.*;

class EventHistoryTest {
    private static final EmployeeId ALICE = new EmployeeId("alice");
    private static final EmployeeId BOB = new EmployeeId("bob");
    private final TrackingEvent firstIn = event(1, "2027-01-04T08:00", Type.IN);
    private final TrackingEvent firstOut = event(2, "2027-01-04T12:00", Type.OUT);
    private final TrackingEvent secondIn = event(3, "2027-01-04T13:00", Type.IN);

    @Test
    void pairsEntriesWithTheirExits() {
        EventHistory history = historyOf(ALICE, List.of(firstIn, firstOut, secondIn));
        assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00"), openStay("2027-01-04T13:00")), history.stays());
        assertTrue(history.isComplete());
    }

    @Test
    void givesTheSameResultWhateverTheArrivalOrder() {
        EventHistory ordered = historyOf(ALICE, List.of(firstIn, firstOut, secondIn));
        assertEquals(ordered, historyOf(ALICE, List.of(secondIn, firstOut, firstIn)));
    }

    @Test
    void stopsBeforeAMissingEventAndRecoversWhenItArrives() {
        EventHistory incomplete = historyOf(ALICE, List.of(firstIn, secondIn));
        assertFalse(incomplete.isComplete());
        assertEquals(List.of(openStay("2027-01-04T08:00")), incomplete.stays());
        EventHistory recovered = historyOf(ALICE, List.of(firstIn, secondIn, firstOut));
        assertTrue(recovered.isComplete());
        assertEquals(2, recovered.stays().size());
    }

    @Test
    void waitsForTheFirstEvent() {
        EventHistory history = historyOf(ALICE, List.of(firstOut));
        assertFalse(history.isComplete());
        assertEquals(List.of(), history.stays());
        assertTrue(historyOf(ALICE, List.of()).isComplete());
    }

    @Test
    void interleavedEmployeesHaveIndependentSequences() {
        List<TrackingEvent> received = List.of(firstIn, eventOf(BOB, 1, "2027-01-04T08:01", Type.IN), eventOf(BOB, 3, "2027-01-04T10:00", Type.IN), firstOut);
        assertTrue(historyOf(ALICE, received).isComplete());
        assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00")), historyOf(ALICE, received).stays());
        assertFalse(historyOf(BOB, received).isComplete());
        assertEquals(List.of(openStay("2027-01-04T08:01")), historyOf(BOB, received).stays());
    }

    @Test
    void rejectsEventsOfAnotherEmployee() {
        List<TrackingEvent> mixed = List.of(firstIn, eventOf(BOB, 1, "2027-01-04T08:01", Type.IN));
        assertThrows(IllegalArgumentException.class, () -> new EventHistory(ALICE, mixed));
    }

    private EventHistory historyOf(EmployeeId employee, List<TrackingEvent> received) {
        return new EventHistory(employee, received.stream().filter(event -> event.employee().equals(employee)).toList());
    }

    private TrackingEvent event(int sequence, String ts, Type type) {
        return eventOf(ALICE, sequence, ts, type);
    }

    private TrackingEvent eventOf(EmployeeId employee, int sequence, String ts, Type type) {
        return new TrackingEvent(new TrackingEventId(employee.value() + "-" + sequence), employee, new BuildingId("building"), sequence, at(ts), type, Origin.DEVICE);
    }
}
