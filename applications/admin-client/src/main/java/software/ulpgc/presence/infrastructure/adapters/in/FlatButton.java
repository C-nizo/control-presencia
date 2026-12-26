package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

class FlatButton extends JButton {
    private static final int ARC = 10;
    private final Color fill;
    private final Color line;

    private FlatButton(String text, String name, Color fill, Color line, Color foreground) {
        super(text);
        this.fill = fill;
        this.line = line;
        setName(name);
        setForeground(foreground);
        setFont(Theme.font(Font.BOLD, 14));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
    }

    static FlatButton primary(String text, String name) {
        return new FlatButton(text, name, Theme.ACCENT, Theme.ACCENT, Color.WHITE);
    }

    static FlatButton secondary(String text, String name) {
        return new FlatButton(text, name, Theme.SURFACE, Theme.ACCENT, Theme.ACCENT);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setColor(isEnabled() ? fillForState() : Theme.BACKGROUND);
        canvas.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        canvas.setColor(isEnabled() ? line : Theme.LINE);
        canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        if (isFocusOwner()) canvas.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, ARC, ARC);
        canvas.dispose();
        super.paintComponent(graphics);
    }

    private Color fillForState() {
        if (getModel().isPressed()) return darker(0.85);
        return getModel().isRollover() ? darker(0.93) : fill;
    }

    private Color darker(double factor) {
        return new Color((int) (fill.getRed() * factor), (int) (fill.getGreen() * factor), (int) (fill.getBlue() * factor));
    }
}
