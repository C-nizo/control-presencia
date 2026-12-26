package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.Rectangle;

class Notice extends WrappingText {
    Notice(String name, int width) {
        super(name, width, Font.PLAIN, 14, Theme.MUTED);
    }

    void clear() {
        show("", Theme.MUTED);
    }

    void progress(String text) {
        show(text, Theme.MUTED);
    }

    void success(String text) {
        show(text, Theme.SUCCESS);
    }

    void warning(String text) {
        show(text, Theme.WARNING);
    }

    void error(String text) {
        show(text, Theme.ERROR);
    }

    private void show(String text, Color color) {
        setForeground(color);
        setText(text);
        if (!text.isEmpty()) SwingUtilities.invokeLater(() -> scrollRectToVisible(new Rectangle(getSize())));
    }
}
