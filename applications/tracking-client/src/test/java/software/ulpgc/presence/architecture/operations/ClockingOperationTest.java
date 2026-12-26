package software.ulpgc.presence.architecture.operations;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class ClockingOperationTest {
    private static final BuildingId BUILDING = new BuildingId("A20");
    private final FakeTrackingService service = new FakeTrackingService();
    private final ClockingOperation operation = new ClockingOperation(service, BUILDING);

    @Test
    void identifiesAPersonIgnoringCaseAndSpaces() {
        assertEquals(FakeTrackingService.EMPLOYEE, operation.identify(" u101 ").join().employee());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "U", "U 101", "../events", "ÁLVARO"})
    void rejectsInvalidIdentifiersWithoutAskingTheService(String text) {
        service.failQueries(Failure.NO_RESPONSE);
        assertFailure(Failure.INVALID_EMPLOYEE_ID, operation.identify(text));
    }

    @Test
    void alternatesEntriesAndExits() {
        EmployeeTrack inside = operation.clock(track(), TrackingEvent.Type.IN).join();
        assertTrue(inside.isInside());
        assertFalse(operation.clock(inside, TrackingEvent.Type.OUT).join().isInside());
    }

    @Test
    void recognisesAClockingWhoseConfirmationWasLost() {
        EmployeeTrack before = track();
        service.loseConfirmation();
        assertFailure(Failure.NO_RESPONSE, operation.clock(before, TrackingEvent.Type.IN));
        assertTrue(operation.verify(before, TrackingEvent.Type.IN).join().recorded());
    }

    @Test
    void recognisesAClockingThatNeverArrived() {
        assertFalse(operation.verify(track(), TrackingEvent.Type.IN).join().recorded());
    }

    @Test
    void doesNotTakeAnOlderClockingAsTheAttempt() {
        service.recordElsewhere(BUILDING, TrackingEvent.Type.IN);
        assertFalse(operation.verify(track(), TrackingEvent.Type.IN).join().recorded());
    }

    @Test
    void doesNotTakeAClockingFromAnotherBuildingAsTheAttempt() {
        EmployeeTrack before = track();
        service.recordElsewhere(new BuildingId("B30"), TrackingEvent.Type.IN);
        assertFalse(operation.verify(before, TrackingEvent.Type.IN).join().recorded());
    }

    private EmployeeTrack track() {
        return service.findTrack(FakeTrackingService.EMPLOYEE).join();
    }

    private void assertFailure(Failure expected, CompletableFuture<?> task) {
        assertEquals(expected, ServiceException.failureOf(assertThrows(CompletionException.class, task::join)));
    }
}
