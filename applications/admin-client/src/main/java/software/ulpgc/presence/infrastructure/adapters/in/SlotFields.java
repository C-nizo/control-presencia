package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.TimeSlot;

import javax.swing.Box;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.Font;

class SlotFields extends JPanel {
    private final TimeField start;
    private final TimeField end;

    SlotFields(String name, String start, String end) {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        this.start = new TimeField(name + "-start", start);
        this.end = new TimeField(name + "-end", end);
        Theme.transparent(this);
        add(this.start);
        add(Box.createHorizontalStrut(8));
        add(Theme.label("a", Font.PLAIN, 14, Theme.MUTED));
        add(Box.createHorizontalStrut(8));
        add(this.end);
    }

    TimeSlot slot() {
        return new TimeSlot(start.time(), end.time());
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        start.setEnabled(enabled);
        end.setEnabled(enabled);
    }
}
