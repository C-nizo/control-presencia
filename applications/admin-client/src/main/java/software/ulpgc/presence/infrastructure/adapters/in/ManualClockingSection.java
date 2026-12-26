package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.ClockingCheck;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.in.DirectoryInteraction;
import software.ulpgc.presence.architecture.ports.in.ManualClockingInteraction;

import java.awt.Color;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

class ManualClockingSection extends Section {
    private static final String CHOOSE_EMPLOYEE = "Elige un empleado.";
    private final Selector<DirectoryEntry> employee = new Selector<>("employee", entry -> entry.id() + " · " + entry.name());
    private final Selector<DirectoryEntry> building = new Selector<>("building", entry -> entry.id() + " · " + entry.name());
    private final DateField date = new DateField("date");
    private final TimeField time = new TimeField("time", "");
    private final StatusBadge status = new StatusBadge("status");
    private final FlatButton clockIn = FlatButton.primary("Añadir entrada", "clock-in");
    private final FlatButton clockOut = FlatButton.primary("Añadir salida", "clock-out");
    private final FlatButton check = FlatButton.secondary("Comprobar estado", "check");
    private final Notice notice = new Notice("form-notice", Form.WIDTH);
    private final Listing<TrackingEvent> listing;
    private final ManualClockingInteraction clockings;
    private final DirectoryInteraction employees;
    private final DirectoryInteraction buildings;
    private final ZoneId zone;
    private final DateTimeFormatter moment;
    private Optional<EmployeeTrack> confirmed = Optional.empty();
    private CompletableFuture<EmployeeTrack> latest = new CompletableFuture<>();
    private Runnable pendingCheck = this::showTrack;

    ManualClockingSection(ManualClockingInteraction clockings, DirectoryInteraction employees, DirectoryInteraction buildings, ZoneId zone) {
        super("Fichaje manual");
        this.clockings = clockings;
        this.employees = employees;
        this.buildings = buildings;
        this.zone = zone;
        this.moment = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withZone(zone);
        this.listing = new Listing<>("events", "Todavía no hay fichajes.", this::cellsOf, "Momento", "Tipo", "Edificio", "Origen");
        arrange("Corrige un olvido añadiendo el fichaje que falta. Los anteriores no se modifican.", listing, new Form("Nuevo fichaje")
                .field("Empleado", employee)
                .compact(status)
                .field("Edificio", building)
                .field("Fecha", date)
                .field("Hora", time)
                .hint("Debe ser posterior al último fichaje y no puede ser futura.")
                .actions(clockIn, clockOut)
                .item(notice)
                .actions(check));
        employee.addActionListener(event -> employeeChanged());
        clockIn.addActionListener(event -> submit(Clocking.Type.IN));
        clockOut.addActionListener(event -> submit(Clocking.Type.OUT));
        check.addActionListener(event -> pendingCheck.run());
        forget("Sin consultar", Theme.MUTED);
    }

    @Override
    void refresh() {
        if (!employee.isEnabled()) return;
        UiTask.run(employees.findAll(), found -> {
            employee.showChoices(found);
            showTrack();
        }, failure -> notice.error(FailureText.of(failure)));
        UiTask.run(buildings.findAll(), building::showChoices, failure -> notice.error(FailureText.of(failure)));
    }

    private void employeeChanged() {
        notice.clear();
        showTrack();
    }

    private void showTrack() {
        forget("Sin consultar", Theme.MUTED);
        employee.selected().ifPresentOrElse(this::findTrack, () -> listing.showNothing(CHOOSE_EMPLOYEE));
    }

    private void findTrack(DirectoryEntry entry) {
        CompletableFuture<EmployeeTrack> task = clockings.findTrack(entry);
        latest = task;
        listing.showNothing("Cargando…");
        UiTask.run(task, track -> {
            if (task == latest) confirm(track);
        }, failure -> {
            if (task == latest) unconfirmed(FailureText.of(failure), this::showTrack);
        });
    }

    private void submit(Clocking.Type type) {
        try {
            Clocking clocking = clockingOf(type);
            confirmed.ifPresent(track -> record(track, clocking));
        } catch (InvalidInputException e) {
            notice.error(e.getMessage());
        }
    }

    private Clocking clockingOf(Clocking.Type type) {
        Instant ts = date.date().atTime(time.time()).atZone(zone).toInstant();
        return Clocking.manual(building.required("Elige un edificio.").id(), ts, type);
    }

    private void record(EmployeeTrack track, Clocking clocking) {
        employee.setEnabled(false);
        forget("Registrando", Theme.MUTED);
        notice.progress("Registrando…");
        UiTask.run(clockings.record(track, clocking), updated -> {
            confirm(updated);
            notice.success("Fichaje registrado.");
        }, failure -> failed(track, clocking, failure));
    }

    private void failed(EmployeeTrack track, Clocking clocking, Failure failure) {
        if (failure.leavesDoubt()) notice.warning("No ha llegado la confirmación y no se sabe si el fichaje se ha guardado. Consultando el estado…");
        else notice.error(FailureText.of(failure));
        verify(track, clocking, failure);
    }

    private void verify(EmployeeTrack track, Clocking clocking, Failure failure) {
        employee.setEnabled(false);
        forget("Consultando", Theme.MUTED);
        UiTask.run(clockings.verify(track, clocking), result -> verified(result, failure),
                error -> unconfirmed("No se ha podido confirmar el estado. Podrás volver a registrar cuando se compruebe.", () -> verify(track, clocking, failure)));
    }

    private void verified(ClockingCheck result, Failure failure) {
        confirm(result.track());
        if (!failure.leavesDoubt()) notice.error(FailureText.of(failure));
        else if (result.recorded()) notice.success("Comprobado: el fichaje sí se había guardado. No hace falta repetirlo.");
        else notice.warning("Comprobado: el fichaje no consta. Puedes intentarlo de nuevo.");
    }

    private void confirm(EmployeeTrack track) {
        confirmed = Optional.of(track);
        listing.showItems(track.events().reversed());
        status.show(track.isInside() ? "Dentro" : "Fuera", track.isInside() ? Theme.SUCCESS : Theme.MUTED);
        clockIn.setEnabled(!track.isInside());
        clockOut.setEnabled(track.isInside());
        employee.setEnabled(true);
        check.setVisible(false);
        notice.clear();
    }

    private void unconfirmed(String text, Runnable retry) {
        forget("Sin confirmar", Theme.WARNING);
        notice.warning(text);
        pendingCheck = retry;
        check.setVisible(true);
        employee.setEnabled(true);
    }

    private void forget(String text, Color color) {
        confirmed = Optional.empty();
        status.show(text, color);
        clockIn.setEnabled(false);
        clockOut.setEnabled(false);
        check.setVisible(false);
    }

    private List<String> cellsOf(TrackingEvent event) {
        Clocking clocking = event.clocking();
        return List.of(
                moment.format(clocking.ts()),
                clocking.type() == Clocking.Type.IN ? "Entrada" : "Salida",
                clocking.buildingId(),
                clocking.origin() == Clocking.Origin.MANUAL ? "Manual" : "Punto de fichaje"
        );
    }
}
