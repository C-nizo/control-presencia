package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.JOptionPane;
import java.awt.Font;

public class ConfirmationDialog implements Confirmation {
    private static final Object[] OPTIONS = {"Dar de baja", "Cancelar"};

    @Override
    public boolean confirm(String question) {
        WrappingText text = new WrappingText("question", 360, Font.PLAIN, 14, Theme.TEXT);
        text.setText(question);
        return JOptionPane.showOptionDialog(null, text, "Confirmar baja", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, OPTIONS, OPTIONS[1]) == JOptionPane.YES_OPTION;
    }
}
