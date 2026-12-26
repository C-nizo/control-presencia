package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

class StatusBadge extends JLabel {
    StatusBadge(String name) {
        setName(name);
        setFont(Theme.font(Font.BOLD, 15));
        setForeground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
    }

    void show(String text, Color color) {
        setBackground(color);
        setText(text);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setColor(getBackground());
        canvas.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        canvas.dispose();
        super.paintComponent(graphics);
    }
}
