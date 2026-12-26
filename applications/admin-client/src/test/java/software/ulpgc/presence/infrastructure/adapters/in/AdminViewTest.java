package software.ulpgc.presence.infrastructure.adapters.in;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.operations.FakeServices;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.*;

class AdminViewTest {
    private static final List<DayOfWeek> WEEKDAYS = List.of(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY);
    private static final LocalDate MONDAY_DATE = LocalDate.of(2027, 1, 4);
    private final FakeServices services = new FakeServices();
    private boolean confirms = true;
    private AdminView view;

    @BeforeEach
    void openView() throws Exception {
        services.employees.entries.add(new DirectoryEntry("U101", "Ada Example", true));
        services.employees.entries.add(new DirectoryEntry("U102", "Bruno Example", true));
        services.buildings.entries.add(new DirectoryEntry("A20", "Main", true));
        view = onScreen(() -> new AdminView(services.interactions(), question -> confirms, ZoneId.of("Europe/Madrid")));
    }

    @Test
    void addsAndDeactivatesEmployees() throws Exception {
        type("id", "u103");
        type("name", "Carla Example");
        click("add");
        waitUntil(() -> rows("entries") == 3);
        assertEquals("Alta registrada.", textOf("form-notice"));
        assertEquals("", textOf("id"));
        select("entries", 2);
        click("deactivate");
        waitUntil(() -> cell("entries", 2, 2).equals("De baja"));
    }

    @Test
    void deactivatesOnlyAfterConfirming() throws Exception {
        confirms = false;
        waitUntil(() -> rows("entries") == 2);
        click("deactivate");
        waitUntil(() -> textOf("form-notice").startsWith("Selecciona"));
        select("entries", 0);
        click("deactivate");
        waitUntil(() -> textOf("form-notice").equals("No se ha cambiado nada."));
        assertTrue(services.employees.entries.getFirst().active());
    }

    @Test
    void keepsTheDataWhenTheServiceRejectsIt() throws Exception {
        services.writeFailure = Optional.of(Failure.EMPLOYEE_ALREADY_EXISTS);
        type("id", "U101");
        click("add");
        waitUntil(() -> textOf("form-notice").equals(FailureText.of(Failure.EMPLOYEE_ALREADY_EXISTS)));
        assertEquals("U101", textOf("id"));
    }

    @Test
    void reloadsTheListWhenASavingIsNotConfirmed() throws Exception {
        services.loseConfirmation = true;
        type("id", "U103");
        click("add");
        waitUntil(() -> rows("entries") == 3 && textOf("form-notice").contains("no se sabe"));
    }

    @Test
    void keepsTheSelectionWhenTheListIsReloaded() throws Exception {
        select("entries", 1);
        services.employees.entries.addFirst(new DirectoryEntry("U100", "Zoe Example", true));
        open("Empleados");
        waitUntil(() -> rows("entries") == 3);
        click("deactivate");
        waitUntil(() -> cell("entries", 2, 2).equals("De baja"));
        assertEquals("U102", cell("entries", 2, 0));
    }

    @Test
    void createsTheThreeTypesOfSchedule() throws Exception {
        open("Horarios");
        type("name", "Office");
        click("add");
        waitUntil(() -> rows("schedules") == 1);
        choose("type", 1);
        type("name", "Shop");
        click("day-SATURDAY");
        click("add");
        waitUntil(() -> rows("schedules") == 2);
        choose("type", 2);
        type("name", "Hospital");
        type("cycle-start", "04/01/2027");
        type("cycle-1-start", "22:00");
        type("cycle-1-end", "6:00");
        choose("cycle-type-2", 2);
        click("add-day");
        choose("cycle-type-3", 1);
        type("cycle-3-end", "08:00");
        click("works-on-holidays");
        click("add");
        waitUntil(() -> rows("schedules") == 3);
        assertEquals(List.of(
                new Schedule("Office", false, new SchedulePlan.Continuous(WEEKDAYS, slot(8, 16))),
                new Schedule("Shop", false, new SchedulePlan.Split(List.of(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY), List.of(slot(9, 13), slot(16, 20)))),
                new Schedule("Hospital", true, new SchedulePlan.Rotating(MONDAY_DATE, List.of(
                        new CycleDay(CycleDay.Type.REGULAR, Optional.of(slot(22, 6))),
                        CycleDay.rest(),
                        new CycleDay(CycleDay.Type.GUARD, Optional.of(slot(8, 8))))))
        ), services.schedules.stream().map(SavedSchedule::schedule).toList());
        assertEquals("Ciclo de 3 días desde el 04/01/2027: ordinario 22:00–06:00, descanso, guardia 08:00–08:00", cell("schedules", 2, 2));
    }

    @Test
    void createsSplitSchedulesWithMoreThanTwoSlots() throws Exception {
        open("Horarios");
        choose("type", 1);
        type("name", "Restaurant");
        assertFalse(onScreen(() -> find("remove-slot").isEnabled()));
        click("add-slot");
        click("add");
        assertTrue(textOf("form-notice").startsWith("Escribe las horas"));
        type("slot-3-start", "21:00");
        type("slot-3-end", "23:00");
        click("add");
        waitUntil(() -> rows("schedules") == 1);
        assertEquals(new SchedulePlan.Split(WEEKDAYS, List.of(slot(9, 13), slot(16, 20), slot(21, 23))), services.schedules.getFirst().schedule().plan());
    }

    @Test
    void explainsInvalidTimesWithoutSendingThem() throws Exception {
        open("Horarios");
        type("slot-start", "25:00");
        click("add");
        assertTrue(textOf("form-notice").startsWith("Escribe las horas"));
        assertEquals(List.of(), services.schedules);
    }

    @Test
    void assignsAndEndsSchedules() throws Exception {
        services.schedules.add(new SavedSchedule("s1", new Schedule("Office", false, new SchedulePlan.Continuous(WEEKDAYS, slot(8, 16)))));
        open("Asignaciones");
        waitUntil(() -> choices("employee") == 2 && choices("schedule") == 1);
        click("assign");
        assertEquals("Elige un empleado.", textOf("assign-notice"));
        choose("employee", 0);
        choose("schedule", 0);
        type("from", "04/01/2027");
        click("assign");
        waitUntil(() -> rows("assignments") == 1);
        assertEquals("Sin fecha final", cell("assignments", 0, 2));
        select("assignments", 0);
        type("end", "31/01/2027");
        click("close");
        waitUntil(() -> rows("assignments") == 1 && cell("assignments", 0, 2).equals("31/01/2027"));
    }

    @Test
    void addsAndRemovesHolidays() throws Exception {
        open("Festivos");
        type("date", "31/02/2027");
        click("add");
        assertTrue(textOf("form-notice").startsWith("Escribe la fecha"));
        type("date", "06/01/2027");
        type("name", "Epifanía");
        click("add");
        waitUntil(() -> rows("holidays") == 1);
        assertEquals(List.of(new Holiday(LocalDate.of(2027, 1, 6), "Epifanía")), services.holidays);
        select("holidays", 0);
        click("remove");
        waitUntil(() -> services.holidays.isEmpty() && rows("holidays") == 0);
    }

    @Test
    void recordsManualClockingsInTheConfiguredZone() throws Exception {
        openManualClocking();
        type("date", "04/01/2027");
        type("time", "09:00");
        click("clock-in");
        waitUntil(() -> textOf("status").equals("Dentro"));
        assertEquals(Clocking.manual("A20", Instant.parse("2027-01-04T08:00:00Z"), Clocking.Type.IN), services.events.getFirst().clocking());
        assertEquals("04/01/2027 09:00", cell("events", 0, 0));
        assertActions(false, true);
    }

    @Test
    void verifiesAManualClockingBeforeAllowingAnother() throws Exception {
        openManualClocking();
        type("date", "04/01/2027");
        type("time", "09:00");
        services.loseConfirmation = true;
        services.readFailure = Optional.of(Failure.NO_RESPONSE);
        click("clock-in");
        waitUntil(() -> isVisible("check"));
        assertEquals("Sin confirmar", textOf("status"));
        assertActions(false, false);
        services.readFailure = Optional.empty();
        click("check");
        waitUntil(() -> textOf("form-notice").contains("sí se había guardado"));
        assertActions(false, true);
        assertEquals(1, services.clockings);
    }

    @Test
    void offersARetryWhenTheManualClockingIsNotRecorded() throws Exception {
        openManualClocking();
        type("date", "04/01/2027");
        type("time", "09:00");
        services.writeFailure = Optional.of(Failure.UNEXPECTED);
        click("clock-in");
        waitUntil(() -> textOf("form-notice").contains("no consta"));
        assertActions(true, false);
    }

    @Test
    void leavingAnUnconfirmedClockingAlsoRequiresAConfirmedStatus() throws Exception {
        openManualClocking();
        type("date", "04/01/2027");
        type("time", "09:00");
        services.loseConfirmation = true;
        services.readFailure = Optional.of(Failure.NO_RESPONSE);
        click("clock-in");
        waitUntil(() -> isVisible("check"));
        choose("employee", 1);
        choose("employee", 0);
        waitUntil(() -> isVisible("check"));
        assertActions(false, false);
        services.readFailure = Optional.empty();
        click("check");
        waitUntil(() -> textOf("status").equals("Dentro"));
        assertActions(false, true);
        assertEquals(1, services.clockings);
    }

    private void openManualClocking() throws Exception {
        open("Fichaje manual");
        waitUntil(() -> choices("employee") == 2 && choices("building") == 1);
        choose("employee", 0);
        choose("building", 0);
        waitUntil(() -> textOf("status").equals("Fuera"));
    }

    private static TimeSlot slot(int start, int end) {
        return new TimeSlot(LocalTime.of(start, 0), LocalTime.of(end, 0));
    }

    private void open(String section) throws Exception {
        click("menu-" + section);
    }

    private void assertActions(boolean in, boolean out) throws Exception {
        assertEquals(in, onScreen(() -> find("clock-in").isEnabled()));
        assertEquals(out, onScreen(() -> find("clock-out").isEnabled()));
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

    private void choose(String name, int index) throws Exception {
        onScreen(() -> {
            ((JComboBox<?>) find(name)).setSelectedIndex(index);
            return null;
        });
    }

    private void select(String name, int row) throws Exception {
        waitUntil(() -> rows(name) > row);
        onScreen(() -> {
            ((JTable) find(name)).setRowSelectionInterval(row, row);
            return null;
        });
    }

    private int choices(String name) throws Exception {
        return onScreen(() -> ((JComboBox<?>) find(name)).getItemCount());
    }

    private int rows(String name) throws Exception {
        return onScreen(() -> ((JTable) find(name)).getRowCount());
    }

    private String cell(String name, int row, int column) throws Exception {
        return onScreen(() -> ((JTable) find(name)).getValueAt(row, column).toString());
    }

    private String textOf(String name) throws Exception {
        return onScreen(() -> find(name) instanceof JLabel label ? label.getText() : ((JTextComponent) find(name)).getText());
    }

    private boolean isVisible(String name) throws Exception {
        return onScreen(() -> find(name).isVisible());
    }

    private Component find(String name) {
        return visibleIn(view).filter(component -> name.equals(component.getName())).findFirst().orElseThrow();
    }

    private Stream<Component> visibleIn(Component component) {
        if ((component instanceof Section || component instanceof PlanEditor) && !component.isVisible()) return Stream.empty();
        return component instanceof Container container
                ? Stream.concat(Stream.of(component), Stream.of(container.getComponents()).flatMap(this::visibleIn))
                : Stream.of(component);
    }

    private void waitUntil(Callable<Boolean> condition) {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            while (!condition.call()) Thread.sleep(5);
        });
    }

    private <T> T onScreen(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return action.call();
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
