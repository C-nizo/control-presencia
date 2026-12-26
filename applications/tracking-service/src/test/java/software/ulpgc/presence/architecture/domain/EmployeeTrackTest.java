package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.Clocking.Origin;
import software.ulpgc.presence.architecture.model.Clocking.Type;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeTrackTest {
    private static final Instant MORNING = Instant.parse("2027-01-04T08:00:00Z");
    private final EmployeeTrack empty = new EmployeeTrack(Optional.empty());

    @Test
    void numbersAlternatingEvents() {
        TrackingEvent entry = empty.next(clocking(Type.IN, MORNING));
        TrackingEvent exit = after(entry).next(clocking(Type.OUT, MORNING.plusSeconds(60)));
        assertEquals(1, entry.sequence());
        assertEquals(2, exit.sequence());
        assertFalse(empty.isInside());
        assertTrue(after(entry).isInside());
        assertFalse(after(exit).isInside());
    }

    @Test
    void rejectsRepeatedEntriesAndUnmatchedExits() {
        TrackingEvent entry = empty.next(clocking(Type.IN, MORNING));
        assertFailure(Failure.DUPLICATE_CLOCK_IN, after(entry), clocking(Type.IN, MORNING.plusSeconds(60)));
        assertFailure(Failure.CLOCK_OUT_WITHOUT_CLOCK_IN, empty, clocking(Type.OUT, MORNING));
    }

    @Test
    void rejectsEventsThatAreNotLaterThanTheLastOne() {
        TrackingEvent entry = empty.next(clocking(Type.IN, MORNING));
        assertFailure(Failure.EVENT_OUT_OF_ORDER, after(entry), clocking(Type.OUT, MORNING));
        assertFailure(Failure.EVENT_OUT_OF_ORDER, after(entry), clocking(Type.OUT, MORNING.minusSeconds(1)));
    }

    private EmployeeTrack after(TrackingEvent event) {
        return new EmployeeTrack(Optional.of(event));
    }

    private Clocking clocking(Type type, Instant ts) {
        return new Clocking(new EmployeeId("U101"), new BuildingId("A20"), ts, type, Origin.DEVICE);
    }

    private void assertFailure(Failure failure, EmployeeTrack track, Clocking clocking) {
        assertEquals(failure, assertThrows(OperationException.class, () -> track.next(clocking)).failure());
    }
}
