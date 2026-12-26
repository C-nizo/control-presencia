package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.Answer;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.PresenceQuery;
import software.ulpgc.presence.architecture.model.PresenceStatus;
import software.ulpgc.presence.architecture.ports.in.PresenceInteraction;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

class QueryBar extends JPanel {
    private static final int NOTICE_WIDTH = 460;
    private static final String UNKNOWN = "Sin consultar";
    private final Selector<Employee> employee = new Selector<>("employee", person -> person.id() + " · " + person.name());
    private final DateField from = new DateField("from");
    private final DateField to = new DateField("to");
    private final StatusBadge status = new StatusBadge("status");
    private final Notice notice = new Notice("query-notice", NOTICE_WIDTH);
    private final LatestTask latestStatus = new LatestTask();
    private final PresenceInteraction presence;
    private final Clock clock;
    private final Consumer<Optional<PresenceQuery>> onQuery;

    QueryBar(PresenceInteraction presence, Clock clock, Consumer<Optional<PresenceQuery>> onQuery) {
        super(new BorderLayout(0, 12));
        this.presence = presence;
        this.clock = clock;
        this.onQuery = onQuery;
        Theme.card(this);
        FlatButton query = FlatButton.primary("Consultar", "query");
        add(row(column("Empleado", employee), column("Desde", from), column("Hasta", to), column(" ", query), column("Ahora", status)), BorderLayout.NORTH);
        add(row(shortcut("Hoy", "today", Period::of), shortcut("Últimos 7 días", "week", today -> Period.lastDays(7, today)),
                shortcut("Este mes", "month", Period::monthOf), notice), BorderLayout.CENTER);
        showPeriod(Period.monthOf(LocalDate.now(clock)));
        status.show(UNKNOWN, Theme.MUTED);
        query.addActionListener(event -> query());
        from.addActionListener(event -> query());
        to.addActionListener(event -> query());
        employee.addActionListener(event -> query());
    }

    void loadEmployees() {
        notice.progress("Cargando empleados…");
        UiTask.run(presence.findEmployees(), found -> {
            employee.showChoices(found);
            notice.progress(found.isEmpty() ? "Todavía no hay empleados." : "Elige un empleado.");
        }, failure -> notice.error("No se han podido cargar los empleados. " + FailureText.of(failure)));
    }

    private void query() {
        if (employee.getItemCount() == 0) {
            loadEmployees();
            return;
        }
        try {
            PresenceQuery query = new PresenceQuery(employee.required("Elige un empleado."), period());
            notice.clear();
            showStatusOf(query.employee());
            onQuery.accept(Optional.of(query));
        } catch (InvalidInputException e) {
            notice.error(e.getMessage());
            latestStatus.discard();
            status.show(UNKNOWN, Theme.MUTED);
            onQuery.accept(Optional.empty());
        }
    }

    private Period period() {
        LocalDate start = from.date();
        LocalDate end = to.date();
        if (end.isBefore(start)) throw new InvalidInputException("La fecha final no puede ser anterior a la inicial.");
        return new Period(start, end);
    }

    private void showStatusOf(Employee person) {
        status.show("Consultando", Theme.MUTED);
        latestStatus.run(presence.findStatus(person), this::showStatus, failure -> status.show("No disponible", Theme.MUTED));
    }

    private void showStatus(Answer<PresenceStatus> answer) {
        status.show(PresenceText.nameOf(answer.value()) + (answer.complete() ? "" : " (provisional)"), colorOf(answer.value()));
    }

    private Color colorOf(PresenceStatus value) {
        return switch (value) {
            case PRESENT -> Theme.SUCCESS;
            case PENDING_CLOCK_OUT, LATE -> Theme.WARNING;
            case ABSENT -> Theme.ERROR;
            case OFF_DUTY -> Theme.MUTED;
        };
    }

    private FlatButton shortcut(String text, String name, Function<LocalDate, Period> period) {
        FlatButton button = FlatButton.secondary(text, name);
        button.addActionListener(event -> {
            showPeriod(period.apply(LocalDate.now(clock)));
            query();
        });
        return button;
    }

    private void showPeriod(Period period) {
        from.with(period.from());
        to.with(period.to());
    }

    private JPanel row(JComponent... components) {
        JPanel row = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        for (JComponent component : components) {
            row.add(component);
            row.add(Box.createHorizontalStrut(12));
        }
        return row;
    }

    private JPanel column(String text, JComponent component) {
        JPanel column = Theme.transparent(new JPanel());
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        component.setAlignmentX(LEFT_ALIGNMENT);
        column.add(Theme.labelFor(text, component));
        column.add(Box.createVerticalStrut(4));
        column.add(component);
        return column;
    }
}
