package software.ulpgc.presence.infrastructure.adapters.in;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.operations.ClockingOperation;
import software.ulpgc.presence.architecture.operations.FakeTrackingService;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.time.Duration;
import java.time.ZoneId;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ClockingViewTest {
    private static final BuildingId BUILDING = new BuildingId("A20");
    private final FakeTrackingService service = new FakeTrackingService();
    private ClockingView view;

    @BeforeEach
    void openView() throws Exception {
        view = onScreen(() -> new ClockingView(new ClockingOperation(service, BUILDING), BUILDING, ZoneId.of("Atlantic/Canary")));
    }

    @Test
    void clocksInAndOutShowingTheCurrentStatus() throws Exception {
        identify();
        assertEquals("Fuera", textOf("status"));
        assertActions(true, false);
        click("clock-in");
        waitUntil(() -> textOf("status").equals("Dentro"));
        assertEquals("Entrada registrada a las 08:00.", textOf("clocking-notice"));
        assertEquals("Último fichaje: entrada el lunes 4 de enero a las 08:00, edificio A20.", textOf("last-event"));
        assertActions(false, true);
        click("clock-out");
        waitUntil(() -> textOf("status").equals("Fuera"));
        assertEquals("Salida registrada a las 09:00.", textOf("clocking-notice"));
    }

    @Test
    void explainsUnknownPeople() throws Exception {
        type("employee", "U999");
        click("identify");
        waitUntil(() -> textOf("identification-notice").equals(FailureText.of(Failure.EMPLOYEE_NOT_FOUND)));
        assertTrue(isEnabled("identify"));
    }

    @Test
    void doesNotOfferARetryWhenTheClockingWasRecorded() throws Exception {
        identify();
        service.loseConfirmation();
        click("clock-in");
        waitUntil(() -> textOf("clocking-notice").contains("sí se había guardado"));
        assertEquals("Dentro", textOf("status"));
        assertActions(false, true);
        assertEquals(1, service.recorded());
    }

    @ParameterizedTest
    @EnumSource(value = Failure.class, names = {"NO_RESPONSE", "UNEXPECTED"})
    void offersARetryWhenTheClockingIsNotRecorded(Failure failure) throws Exception {
        identify();
        service.reject(failure);
        click("clock-in");
        waitUntil(() -> textOf("clocking-notice").contains("no consta"));
        assertActions(true, false);
        service.recover();
        click("clock-in");
        waitUntil(() -> textOf("status").equals("Dentro"));
        assertEquals(1, service.recorded());
    }

    @Test
    void blocksNewAttemptsUntilTheStatusIsKnown() throws Exception {
        identify();
        service.loseConfirmation();
        service.failQueries(Failure.NO_RESPONSE);
        click("clock-in");
        waitUntil(() -> isVisible("check"));
        assertEquals("Sin confirmar", textOf("status"));
        assertActions(false, false);
        click("clock-in");
        click("check");
        waitUntil(() -> isVisible("check"));
        assertActions(false, false);
        service.recover();
        click("check");
        waitUntil(() -> textOf("clocking-notice").contains("sí se había guardado"));
        assertActions(false, true);
        assertEquals(1, service.attempts());
    }

    @Test
    void leavingAndComingBackAlsoRequiresAConfirmedStatus() throws Exception {
        identify();
        service.loseConfirmation();
        service.failQueries(Failure.NO_RESPONSE);
        click("clock-in");
        waitUntil(() -> isVisible("check"));
        click("finish");
        type("employee", "U101");
        click("identify");
        waitUntil(() -> textOf("identification-notice").equals(FailureText.of(Failure.NO_RESPONSE)));
        service.recover();
        click("identify");
        waitUntil(() -> has("status"));
        assertEquals("Dentro", textOf("status"));
        assertActions(false, true);
    }

    @Test
    void updatesAnOutdatedStatusAfterARejection() throws Exception {
        identify();
        service.recordElsewhere(new BuildingId("B30"), TrackingEvent.Type.IN);
        service.reject(Failure.DUPLICATE_CLOCK_IN);
        click("clock-in");
        waitUntil(() -> textOf("status").equals("Dentro"));
        assertEquals(FailureText.of(Failure.DUPLICATE_CLOCK_IN), textOf("clocking-notice"));
        assertActions(false, true);
    }

    private void identify() throws Exception {
        type("employee", "u101");
        click("identify");
        waitUntil(() -> has("status"));
    }

    private void assertActions(boolean in, boolean out) throws Exception {
        assertEquals(in, onScreen(() -> isEnabled("clock-in")));
        assertEquals(out, onScreen(() -> isEnabled("clock-out")));
    }

    private void type(String name, String text) throws Exception {
        onScreen(() -> {
            ((JTextComponent) find(name)).setText(text);
            return null;
        });
    }

    private void click(String name) throws Exception {
        onScreen(() -> {
            ((AbstractButton) find(name)).doClick(0);
            return null;
        });
    }

    private String textOf(String name) {
        return find(name) instanceof JLabel label ? label.getText() : ((JTextComponent) find(name)).getText();
    }

    private boolean isEnabled(String name) {
        return find(name).isEnabled();
    }

    private boolean isVisible(String name) {
        return find(name).isVisible();
    }

    private boolean has(String name) {
        return componentsIn(view).anyMatch(component -> name.equals(component.getName()));
    }

    private Component find(String name) {
        return componentsIn(view).filter(component -> name.equals(component.getName())).findFirst().orElseThrow();
    }

    private Stream<Component> componentsIn(Component component) {
        return component instanceof Container container
                ? Stream.concat(Stream.of(component), Stream.of(container.getComponents()).flatMap(this::componentsIn))
                : Stream.of(component);
    }

    private void waitUntil(BooleanSupplier condition) throws Exception {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            while (!onScreen(condition::getAsBoolean)) Thread.sleep(5);
        });
    }

    private <T> T onScreen(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
