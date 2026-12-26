package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.CycleDay;

import javax.swing.Box;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Optional;

class CycleDayFields extends JPanel {
    private final Selector<CycleDay.Type> type;
    private final SlotFields slot;

    CycleDayFields(int number) {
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
