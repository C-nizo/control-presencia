package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

class Theme {
    static final Color BACKGROUND = new Color(0xF1F4F8);
    static final Color SURFACE = Color.WHITE;
    static final Color TEXT = new Color(0x1F2933);
    static final Color MUTED = new Color(0x5A6775);
    static final Color LINE = new Color(0xCBD3DC);
    static final Color ACCENT = new Color(0x1D4E89);
    static final Color SUCCESS = new Color(0x1E6B45);
    static final Color WARNING = new Color(0x8A5300);
    static final Color ERROR = new Color(0xB3261E);

    private Theme() {
    }

    static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Short.MAX_VALUE, label.getPreferredSize().height));
        return label;
    }

    static JLabel labelFor(String text, JComponent field) {
        JLabel label = label(text, Font.BOLD, 13, TEXT);
        label.setLabelFor(field);
        return label;
    }

    static <T extends JTextField> T field(T field, String name) {
        field.setName(name);
        field.setFont(font(Font.PLAIN, 15));
        field.setForeground(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(line(), BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    static JPanel transparent(JPanel panel) {
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    static JPanel card(JPanel panel) {
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(line(), BorderFactory.createEmptyBorder(24, 28, 24, 28)));
        return panel;
    }

    static Border line() {
        return BorderFactory.createLineBorder(LINE);
    }
}
