package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

class MenuButton extends JToggleButton {
    private static final Color SELECTED = new Color(0x163C6B);
    private static final Color HOVER = new Color(0x2A5F9E);
    private static final int WIDTH = 176;
    private static final int HEIGHT = 40;
    private static final int ARC = 10;

    MenuButton(String text) {
        super(text);
        setName("menu-" + text);
        setFont(Theme.font(Font.PLAIN, 15));
        setForeground(Color.WHITE);
        setHorizontalAlignment(SwingConstants.LEFT);
        setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setMaximumSize(new Dimension(WIDTH, HEIGHT));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setColor(isSelected() ? SELECTED : getModel().isRollover() ? HOVER : Theme.ACCENT);
        canvas.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
        canvas.setColor(Color.WHITE);
        if (isFocusOwner()) canvas.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, ARC, ARC);
        canvas.dispose();
        super.paintComponent(graphics);
    }
}
