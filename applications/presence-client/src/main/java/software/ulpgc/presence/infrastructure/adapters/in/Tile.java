package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;

class Tile extends JPanel {
    private static final String EMPTY = "—";
    private final JLabel value = Theme.label(EMPTY, Font.BOLD, 22, Theme.TEXT);

    Tile(String title, String name) {
        Theme.card(this);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        value.setName(name);
        add(Theme.label(title, Font.PLAIN, 13, Theme.MUTED));
        add(value);
    }

    void show(String text, Color color) {
        value.setForeground(color);
        value.setText(text);
    }

    void clear() {
        show(EMPTY, Theme.TEXT);
    }
}
