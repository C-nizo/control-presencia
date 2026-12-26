package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.JTextField;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

class TimeField extends JTextField {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("H:mm");

    TimeField(String name, String text) {
        super(5);
        Theme.field(this, name);
        setText(text);
        setToolTipText("Hora y minutos. Por ejemplo, 08:00");
    }

    LocalTime time() {
        try {
            return LocalTime.parse(getText().strip(), FORMAT);
        } catch (DateTimeException e) {
            throw new InvalidInputException("Escribe las horas con sus minutos. Por ejemplo, 08:00.");
        }
    }
}
