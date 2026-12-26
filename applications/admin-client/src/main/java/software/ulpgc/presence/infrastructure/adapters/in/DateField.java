package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.JTextField;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Optional;

class DateField extends JTextField {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    DateField(String name) {
        super(10);
        Theme.field(this, name);
        setToolTipText("Día, mes y año. Por ejemplo, 04/01/2027");
    }

    static String textOf(LocalDate date) {
        return FORMAT.format(date);
    }

    DateField with(LocalDate date) {
        setText(textOf(date));
        return this;
    }

    LocalDate date() {
        try {
            return LocalDate.parse(getText().strip(), FORMAT);
        } catch (DateTimeException e) {
            throw new InvalidInputException("Escribe la fecha con día, mes y año. Por ejemplo, 04/01/2027.");
        }
    }

    Optional<LocalDate> optionalDate() {
        return getText().isBlank() ? Optional.empty() : Optional.of(date());
    }
}
