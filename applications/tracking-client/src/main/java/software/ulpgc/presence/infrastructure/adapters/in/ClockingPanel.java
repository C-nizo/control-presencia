package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.model.ClockingCheck;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.in.ClockingInteraction;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.Font;

class ClockingPanel extends JPanel {
    private static final int WIDTH = 400;
    private final StatusBadge status = new StatusBadge("status");
    private final WrappingText lastEvent = new WrappingText("last-event", WIDTH, Font.PLAIN, 14, Theme.MUTED);
    private final FlatButton clockIn = FlatButton.primary("Fichar entrada", "clock-in");
    private final FlatButton clockOut = FlatButton.primary("Fichar salida", "clock-out");
    private final FlatButton check = FlatButton.secondary("Comprobar estado", "check");
    private final FlatButton finish = FlatButton.secondary("Terminar", "finish");
    private final Notice notice = new Notice("clocking-notice", WIDTH);
    private final ClockingInteraction clockings;
    private final EventText texts;
    private EmployeeTrack track;
    private Runnable pendingCheck = () -> {};

    ClockingPanel(EmployeeTrack track, ClockingInteraction clockings, EventText texts, Runnable onFinish) {
        this.clockings = clockings;
        this.texts = texts;
        Theme.card(this);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        add(Theme.label(track.employee().value(), Font.BOLD, 26, Theme.TEXT));
        add(Box.createVerticalStrut(10));
        add(status);
        add(Box.createVerticalStrut(14));
        add(lastEvent);
        add(Box.createVerticalStrut(20));
        add(row(clockIn, clockOut));
        add(Box.createVerticalStrut(16));
        add(notice);
        add(Box.createVerticalStrut(16));
        add(row(finish, check));
        clockIn.addActionListener(event -> clock(TrackingEvent.Type.IN));
        clockOut.addActionListener(event -> clock(TrackingEvent.Type.OUT));
        check.addActionListener(event -> pendingCheck.run());
        finish.addActionListener(event -> onFinish.run());
        showConfirmed(track);
    }

    private JPanel row(FlatButton... buttons) {
        JPanel row = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        for (FlatButton button : buttons) {
            row.add(button);
            row.add(Box.createHorizontalStrut(10));
        }
        return row;
    }

    private void clock(TrackingEvent.Type type) {
        block();
        finish.setEnabled(false);
        notice.progress("Registrando…");
        UiTask.run(clockings.clock(track, type), this::recorded, failure -> failed(type, failure));
    }

    private void recorded(EmployeeTrack updated) {
        showConfirmed(updated);
        updated.lastEvent().map(texts::registered).ifPresent(notice::success);
    }

    private void failed(TrackingEvent.Type type, Failure failure) {
        if (failure.leavesDoubt()) notice.warning("No ha llegado la confirmación y no se sabe si el fichaje se ha guardado. Consultando tu estado…");
        else notice.error(FailureText.of(failure));
        verify(type, failure);
    }

    private void verify(TrackingEvent.Type type, Failure failure) {
        block();
        UiTask.run(clockings.verify(track, type), result -> verified(result, failure), error -> unverified(type, failure));
    }

    private void verified(ClockingCheck result, Failure failure) {
        showConfirmed(result.track());
        if (!failure.leavesDoubt()) notice.error(FailureText.of(failure));
        else if (result.recorded()) notice.success("Comprobado: el fichaje sí se había guardado. No hace falta repetirlo.");
        else notice.warning("Comprobado: el fichaje no consta. Puedes intentarlo de nuevo.");
    }

    private void unverified(TrackingEvent.Type type, Failure failure) {
        pendingCheck = () -> {
            notice.progress("Consultando tu estado…");
            verify(type, failure);
        };
        status.show("Sin confirmar", Theme.WARNING);
        notice.warning("No se ha podido confirmar tu estado. Podrás volver a fichar cuando se compruebe.");
        check.setVisible(true);
        finish.setEnabled(true);
    }

    private void showConfirmed(EmployeeTrack confirmed) {
        track = confirmed;
        status.show(track.isInside() ? "Dentro" : "Fuera", track.isInside() ? Theme.SUCCESS : Theme.MUTED);
        lastEvent.setText(texts.lastEventOf(track));
        clockIn.setEnabled(!track.isInside());
        clockOut.setEnabled(track.isInside());
        check.setVisible(false);
        finish.setEnabled(true);
    }

    private void block() {
        clockIn.setEnabled(false);
        clockOut.setEnabled(false);
        check.setVisible(false);
    }
}
