package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JTextArea;
import java.awt.Font;
import java.awt.KeyboardFocusManager;

class ReasonArea extends JTextArea {
    private static final int ROWS = 3;
    private static final int COLUMNS = 20;

    ReasonArea(String name) {
        super(ROWS, COLUMNS);
        setName(name);
        setFont(Theme.font(Font.PLAIN, 15));
        setForeground(Theme.TEXT);
        setLineWrap(true);
        setWrapStyleWord(true);
        setBorder(BorderFactory.createCompoundBorder(Theme.line(), BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
    }
}
