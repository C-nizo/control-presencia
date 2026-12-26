package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.ports.in.ClockingInteraction;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Font;
import java.util.function.Consumer;

class IdentificationPanel extends JPanel {
    private static final int WIDTH = 380;
    private final JTextField employee = Theme.field(new JTextField(24), "employee");
    private final FlatButton identify = FlatButton.primary("Continuar", "identify");
    private final Notice notice = new Notice("identification-notice", WIDTH);
    private final ClockingInteraction clockings;
    private final Consumer<EmployeeTrack> onIdentified;

    IdentificationPanel(ClockingInteraction clockings, Consumer<EmployeeTrack> onIdentified) {
        this.clockings = clockings;
        this.onIdentified = onIdentified;
        Theme.card(this);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        add(Theme.label("Identifícate", Font.BOLD, 26, Theme.TEXT));
        add(Box.createVerticalStrut(4));
        add(Theme.label("Verás tu estado antes de fichar.", Font.PLAIN, 14, Theme.MUTED));
        add(Box.createVerticalStrut(22));
        add(Theme.labelFor("Identificador de empleado", employee));
        add(Box.createVerticalStrut(4));
        add(employee);
        add(Box.createVerticalStrut(18));
        add(identify);
        add(Box.createVerticalStrut(14));
        add(notice);
        identify.addActionListener(event -> identify());
        employee.addActionListener(event -> identify.doClick());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        employee.requestFocusInWindow();
    }

    private void identify() {
        identify.setEnabled(false);
        notice.progress("Consultando tu estado…");
        UiTask.run(clockings.identify(employee.getText()), onIdentified, this::failed);
    }

    private void failed(Failure failure) {
        identify.setEnabled(true);
        notice.error(FailureText.of(failure));
        employee.requestFocusInWindow();
    }
}
