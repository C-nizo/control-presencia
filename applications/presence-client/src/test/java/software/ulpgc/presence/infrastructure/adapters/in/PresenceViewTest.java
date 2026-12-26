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
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PresenceViewTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 4);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-07T12:00:00Z"), ZoneId.of("Europe/Madrid"));
    private final FakeServices services = new FakeServices();
    private PresenceView view;

    @BeforeEach
    void openView() throws Exception {
        services.employees.addAll(List.of(new Employee("U101", "Ada Example"), new Employee("U102", "Bruno Example")));
        services.incidents.put("U101", new ArrayList<>(List.of(incident(Incident.Type.LATE_ARRIVAL, MONDAY), incident(Incident.Type.ABSENCE, MONDAY.plusDays(1)))));
        services.events.add(new TrackingEvent(Instant.parse("2027-01-04T08:20:00Z"), TrackingEvent.Type.IN, "A20", TrackingEvent.Origin.MANUAL));
        view = onScreen(() -> new PresenceView(services.interaction(), CLOCK));
        waitUntil(() -> textOf("query-notice").equals("Elige un empleado."));
    }

    @Test
    void summarizesTheChosenPersonAndPeriod() throws Exception {
        choose("employee", 0);
        waitUntil(() -> rows("days") == 1);
        assertEquals("report U101 2027-01-01 2027-01-07", services.requests.getLast());
        assertEquals("Presente", textOf("status"));
        assertEquals("8 h 0 min", textOf("expected"));
        assertEquals("7 h 40 min", textOf("worked"));
        assertEquals("−20 min", textOf("deviation"));
        assertEquals("2", textOf("pending"));
        assertEquals("0", textOf("justified"));
        assertEquals("Retraso (sin justificar), Ausencia (sin justificar)", cell("days", 0, 4));
    }

    @Test
    void consultsOneDayOrARecentPeriod() throws Exception {
        choose("employee", 0);
        click("today");
        assertEquals("report U101 2027-01-07 2027-01-07", services.requests.getLast());
        click("week");
        assertEquals("report U101 2027-01-01 2027-01-07", services.requests.getLast());
        type("from", "04/01/2027");
        type("to", "05/01/2027");
        click("query");
        assertEquals("report U101 2027-01-04 2027-01-05", services.requests.getLast());
    }

    @Test
    void showsEvents() throws Exception {
        choose("employee", 0);
        open("Registros");
        waitUntil(() -> rows("events") == 1);
        assertEquals(List.of("04/01/2027 09:20", "Entrada", "A20", "Manual"), rowOf("events", 0));
    }

    @Test
    void justifiesTheSelectedIncident() throws Exception {
        openIncidents();
        assertEquals(List.of("04/01/2027", "Retraso", "09:00", "20 min", "Sin justificar", ""), rowOf("incidents", 0));
        click("justify");
        assertEquals("Selecciona una incidencia de la lista.", textOf("justify-notice"));
        select("incidents", 0);
        click("justify");
        assertEquals("Escribe el motivo.", textOf("justify-notice"));
        type("reason", "Medical appointment");
        click("justify");
        waitUntil(() -> rows("incidents") == 2 && cell("incidents", 0, 4).equals("Justificada"));
        assertEquals(List.of("04/01/2027", "Retraso", "09:00", "20 min", "Justificada", "Medical appointment"), rowOf("incidents", 0));
        assertEquals("Sin justificar", cell("incidents", 1, 4));
        assertEquals("Incidencia justificada.", textOf("justify-notice"));
        assertEquals("", textOf("reason"));
        select("incidents", 0);
        assertEquals("Retraso del 04/01/2027. Justificada el 07/01/2027 13:00: Medical appointment", textOf("chosen"));
        open("Resumen");
        waitUntil(() -> textOf("justified").equals("1"));
        assertEquals("7 h 40 min", textOf("worked"));
    }

    @Test
    void filtersByTypeAndSituation() throws Exception {
        openIncidents();
        choose("type", 3);
        waitUntil(() -> rows("incidents") == 1);
        assertEquals("Ausencia", cell("incidents", 0, 1));
        choose("situation", 2);
        waitUntil(() -> rows("incidents") == 0);
        assertEquals("No hay resultados.", textOf("incident-notice"));
        choose("type", 0);
        choose("situation", 1);
        waitUntil(() -> rows("incidents") == 2);
    }

    @Test
    void reloadsWhenItIsNotKnownWhetherTheJustificationWasSaved() throws Exception {
        openIncidents();
        services.failureAfterJustifying = Optional.of(Failure.NO_RESPONSE);
        select("incidents", 0);
        type("reason", "Medical appointment");
        click("justify");
        waitUntil(() -> rows("incidents") == 2 && cell("incidents", 0, 4).equals("Justificada"));
        assertTrue(textOf("justify-notice").startsWith("No ha llegado la confirmación"));
        assertEquals("Medical appointment", textOf("reason"));
    }

    @Test
    void neverKeepsTheResultsOfAnotherPerson() throws Exception {
        openIncidents();
        type("from", "31/02/2027");
        choose("employee", 1);
        assertTrue(textOf("query-notice").startsWith("Escribe la fecha"));
        assertEquals("Sin consultar", textOf("status"));
        assertEquals(0, rows("incidents"));
        choose("type", 0);
        assertEquals(0, rows("incidents"));
        type("from", "08/01/2027");
        click("query");
        assertEquals("La fecha final no puede ser anterior a la inicial.", textOf("query-notice"));
    }

    @Test
    void ignoresAnswersThatArriveAfterAnotherQuery() throws Exception {
        CompletableFuture<Void> slow = new CompletableFuture<>();
        open("Incidencias");
        services.delay = slow;
        choose("employee", 0);
        services.delay = CompletableFuture.completedFuture(null);
        choose("employee", 1);
        waitUntil(() -> textOf("incident-notice").equals("No hay resultados."));
        slow.complete(null);
        onScreen(() -> null);
        assertEquals(0, rows("incidents"));
    }

    @Test
    void warnsAboutProvisionalResultsAndFailures() throws Exception {
        services.complete = false;
        openIncidents();
        assertTrue(textOf("incident-notice").contains("provisional"));
        assertEquals("Presente (provisional)", textOf("status"));
        services.failure = Optional.of(Failure.NO_ASSIGNED_SCHEDULE);
        click("query");
        waitUntil(() -> textOf("incident-notice").contains("ningún horario asignado"));
        assertEquals(0, rows("incidents"));
        assertEquals("No disponible", textOf("status"));
    }

    private void openIncidents() throws Exception {
        open("Incidencias");
        choose("employee", 0);
        waitUntil(() -> rows("incidents") == 2 && textOf("status").startsWith("Presente"));
    }

    private static Incident incident(Incident.Type type, LocalDate date) {
        return new Incident(type, date, Instant.parse(date + "T08:00:00Z"), Duration.ofMinutes(20), Optional.empty());
    }

    private List<String> rowOf(String name, int row) throws Exception {
        return onScreen(() -> Stream.iterate(0, column -> column < ((JTable) find(name)).getColumnCount(), column -> column + 1)
                .map(column -> ((JTable) find(name)).getValueAt(row, column).toString())
                .toList());
    }

    private void open(String section) throws Exception {
        click("menu-" + section);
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

    private int rows(String name) throws Exception {
        return onScreen(() -> ((JTable) find(name)).getRowCount());
    }

    private String cell(String name, int row, int column) throws Exception {
        return onScreen(() -> ((JTable) find(name)).getValueAt(row, column).toString());
    }

    private String textOf(String name) throws Exception {
        return onScreen(() -> find(name) instanceof JLabel label ? label.getText() : ((JTextComponent) find(name)).getText());
    }

    private Component find(String name) {
        return visibleIn(view).filter(component -> name.equals(component.getName())).findFirst().orElseThrow();
    }

    private Stream<Component> visibleIn(Component component) {
        if (component instanceof ResultSection && !component.isVisible()) return Stream.empty();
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
