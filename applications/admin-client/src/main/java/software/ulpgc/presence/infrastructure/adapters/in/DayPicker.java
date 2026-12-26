package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.DayOfWeek;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

class DayPicker extends JPanel {
    private final Map<DayOfWeek, JToggleButton> days = new EnumMap<>(DayOfWeek.class);

    DayPicker() {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        Theme.transparent(this);
        Stream.of(DayOfWeek.values()).forEach(this::addDay);
    }

    List<DayOfWeek> selectedDays() {
        return days.entrySet().stream().filter(day -> day.getValue().isSelected()).map(Map.Entry::getKey).toList();
    }

    private void addDay(DayOfWeek day) {
        DayButton button = new DayButton(day);
        button.setSelected(day.compareTo(DayOfWeek.FRIDAY) <= 0);
        days.put(day, button);
        add(button);
    }

    private static class DayButton extends JToggleButton {
        private static final int SIZE = 40;
        private static final int DISC = 34;

        DayButton(DayOfWeek day) {
            super(ScheduleText.initialOf(day));
            setName("day-" + day.name());
            setToolTipText(ScheduleText.nameOf(day));
            getAccessibleContext().setAccessibleName(ScheduleText.nameOf(day));
            setFont(Theme.font(Font.BOLD, 14));
            setPreferredSize(new Dimension(SIZE, SIZE));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(null);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D canvas = (Graphics2D) graphics.create();
            int margin = (SIZE - DISC) / 2;
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(isSelected() ? Theme.ACCENT : Theme.BACKGROUND);
            canvas.fillOval(margin, margin, DISC, DISC);
            canvas.setColor(isFocusOwner() ? Theme.TEXT : Theme.LINE);
            canvas.drawOval(margin, margin, DISC, DISC);
            canvas.dispose();
            setForeground(isSelected() ? Color.WHITE : Theme.TEXT);
            super.paintComponent(graphics);
        }
    }
}
