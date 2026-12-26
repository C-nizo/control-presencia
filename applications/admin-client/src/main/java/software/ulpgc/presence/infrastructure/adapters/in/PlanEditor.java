package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.SchedulePlan;

import javax.swing.JPanel;
import java.awt.BorderLayout;

abstract class PlanEditor extends JPanel {
    private final String title;

    PlanEditor(String title) {
        super(new BorderLayout());
        this.title = title;
        Theme.transparent(this);
    }

    abstract SchedulePlan plan();

    String title() {
        return title;
    }
}
