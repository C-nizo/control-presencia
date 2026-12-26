package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.CycleDay;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class CycleEditor extends JPanel {
    private final JPanel rows = Theme.transparent(new JPanel());
    private final List<Row> days = new ArrayList<>();
    private final FlatButton addDay = FlatButton.secondary("Añadir día", "add-day");
    private final FlatButton removeDay = FlatButton.secondary("Quitar último", "remove-day");

    CycleEditor() {
        Theme.transparent(this);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JPanel buttons = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        buttons.add(addDay);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(removeDay);
        add(rows);
        add(Box.createVerticalStrut(6));
        add(buttons);
        addDay.addActionListener(event -> addRow());
        removeDay.addActionListener(event -> removeRow());
        addRow();
        addRow();
    }

    List<CycleDay> cycle() {
        return days.stream().map(Row::day).toList();
    }

    private void addRow() {
        Row row = new Row(days.size() + 1);
        days.add(row);
        rows.add(row);
        changed();
    }

    private void removeRow() {
        rows.remove(days.removeLast());
        changed();
    }

    private void changed() {
        removeDay.setEnabled(days.size() > 1);
        revalidate();
        repaint();
    }

    private static class Row extends JPanel {
        private final Selector<CycleDay.Type> type;
        private final SlotFields slot;

        Row(int number) {
            super(new FlowLayout(FlowLayout.LEFT, 0, 3));
            type = new Selector<>("cycle-type-" + number, ScheduleText::nameOf);
            slot = new SlotFields("cycle-" + number, "08:00", "16:00");
            Theme.transparent(this);
            type.showChoices(List.of(CycleDay.Type.values()));
            type.setSelectedIndex(0);
            type.addActionListener(event -> slot.setEnabled(!isRest()));
            add(Theme.label("%2d ".formatted(number), Font.BOLD, 13, Theme.MUTED));
            add(type);
            add(Box.createHorizontalStrut(8));
            add(slot);
        }

        CycleDay day() {
            return isRest() ? CycleDay.rest() : new CycleDay(type.selected().orElseThrow(), Optional.of(slot.slot()));
        }

        private boolean isRest() {
            return type.selected().filter(CycleDay.Type.REST::equals).isPresent();
        }
    }
}
