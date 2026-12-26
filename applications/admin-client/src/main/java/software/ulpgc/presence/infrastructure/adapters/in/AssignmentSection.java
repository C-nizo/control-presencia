package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.AssignedSchedule;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.ports.in.AssignmentInteraction;
import software.ulpgc.presence.architecture.ports.in.DirectoryInteraction;
import software.ulpgc.presence.architecture.ports.in.ScheduleInteraction;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

class AssignmentSection extends Section {
    private static final String CHOOSE_EMPLOYEE = "Elige un empleado.";
    private final Selector<DirectoryEntry> employee = new Selector<>("employee", entry -> entry.id() + " · " + entry.name());
    private final Selector<SavedSchedule> schedule = new Selector<>("schedule", saved -> saved.schedule().name());
    private final DateField from = new DateField("from");
    private final DateField to = new DateField("to");
    private final DateField end = new DateField("end");
    private final FlatButton assign = FlatButton.primary("Asignar", "assign");
    private final FlatButton close = FlatButton.secondary("Cerrar la seleccionada", "close");
    private final Notice assignNotice = new Notice("assign-notice", Form.WIDTH);
    private final Notice closeNotice = new Notice("close-notice", Form.WIDTH);
    private final Submission assigning = new Submission(assignNotice, this::showAssignments, assign, close);
    private final Submission closing = new Submission(closeNotice, this::showAssignments, assign, close);
    private final Listing<AssignedSchedule> listing = new Listing<>("assignments", "Todavía no tiene ningún horario.",
            AssignmentSection::cellsOf, "Horario", "Desde", "Hasta");
    private final AssignmentInteraction assignments;
    private final DirectoryInteraction employees;
    private final ScheduleInteraction schedules;

    AssignmentSection(AssignmentInteraction assignments, DirectoryInteraction employees, ScheduleInteraction schedules, LocalDate today) {
        super("Asignaciones");
        this.assignments = assignments;
        this.employees = employees;
        this.schedules = schedules;
        from.with(today);
        arrange("Horario que sigue cada persona en cada periodo.", listing,
                new Form("Asignar un horario")
                        .field("Empleado", employee)
                        .field("Horario", schedule)
                        .field("Desde", from)
                        .field("Hasta (opcional)", to)
                        .actions(assign)
                        .item(assignNotice),
                new Form("Cerrar una asignación")
                        .hint("Para cambiar de horario, cierra el actual y asigna el nuevo.")
                        .field("Último día", end)
                        .actions(close)
                        .item(closeNotice));
        employee.addActionListener(event -> employeeChanged());
        assign.addActionListener(event -> assigning.run(this::assignment, "Horario asignado.", () -> to.setText("")));
        close.addActionListener(event -> closing.run(() -> assignments.end(listing.selected(), end.date()), "Asignación cerrada.", () -> end.setText("")));
    }

    @Override
    void refresh() {
        UiTask.run(employees.findActive(), found -> {
            employee.showChoices(found);
            showAssignments();
        }, failure -> assignNotice.error(FailureText.of(failure)));
        UiTask.run(schedules.findAll(), schedule::showChoices, failure -> assignNotice.error(FailureText.of(failure)));
    }

    private CompletableFuture<Void> assignment() {
        return assignments.assign(employee.required(CHOOSE_EMPLOYEE), schedule.required("Elige un horario."), new Period(from.date(), to.optionalDate()));
    }

    private void employeeChanged() {
        assignNotice.clear();
        closeNotice.clear();
        showAssignments();
    }

    private void showAssignments() {
        employee.selected().ifPresentOrElse(selected -> listing.load(assignments.findOf(selected)), () -> listing.showNothing(CHOOSE_EMPLOYEE));
    }

    private static List<String> cellsOf(AssignedSchedule assigned) {
        Period period = assigned.assignment().period();
        return List.of(assigned.scheduleName(), DateField.textOf(period.from()), period.to().map(DateField::textOf).orElse("Sin fecha final"));
    }
}
