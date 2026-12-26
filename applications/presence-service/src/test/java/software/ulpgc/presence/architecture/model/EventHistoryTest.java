package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.model.TrackingEvent.Origin;
import software.ulpgc.presence.architecture.model.TrackingEvent.Type;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.presence.architecture.Attendance.*;

class EventHistoryTest {
    private final TrackingEvent firstIn = event(1, "2027-01-04T08:00", Type.IN);
    private final TrackingEvent firstOut = event(2, "2027-01-04T12:00", Type.OUT);
    private final TrackingEvent secondIn = event(3, "2027-01-04T13:00", Type.IN);

    @Test
    void pairsEntriesWithTheirExits() {
        EventHistory history = EventHistory.empty().with(firstIn).with(firstOut).with(secondIn);
        assertEquals(List.of(stay("2027-01-04T08:00", "2027-01-04T12:00"), openStay("2027-01-04T13:00")), history.stays());
        assertTrue(history.isComplete());
    }

    @Test
    void ignoresARepeatedEvent() {
        EventHistory history = EventHistory.empty().with(firstIn).with(firstOut);
        assertEquals(history, history.with(firstIn));
    }

    @Test
    void givesTheSameResultWhateverTheArrivalOrder() {
        EventHistory ordered = EventHistory.empty().with(firstIn).with(firstOut).with(secondIn);
        assertEquals(ordered, EventHistory.empty().with(secondIn).with(firstOut).with(firstIn));
    }

    @Test
    void stopsBeforeAMissingEventAndRecoversWhenItArrives() {
        EventHistory incomplete = EventHistory.empty().with(firstIn).with(secondIn);
        assertFalse(incomplete.isComplete());
        assertEquals(List.of(openStay("2027-01-04T08:00")), incomplete.stays());
        EventHistory recovered = incomplete.with(firstOut);
        assertTrue(recovered.isComplete());
        assertEquals(2, recovered.stays().size());
    }

    @Test
    void waitsForTheFirstEvent() {
        EventHistory history = EventHistory.empty().with(firstOut);
        assertFalse(history.isComplete());
        assertEquals(List.of(), history.stays());
        assertTrue(EventHistory.empty().isComplete());
    }

    private TrackingEvent event(int sequence, String ts, Type type) {
        return new TrackingEvent(new TrackingEventId("event-" + sequence), new EmployeeId("employee"), new BuildingId("building"), sequence, at(ts), type, Origin.DEVICE);
    }
}
