package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.in.HolidayInteraction;

import javax.swing.JTextField;
import java.util.List;

class HolidaySection extends Section {
    private final DateField date = new DateField("date");
    private final JTextField name = Theme.field(new JTextField(), "name");
    private final FlatButton add = FlatButton.primary("Añadir festivo", "add");
    private final FlatButton remove = FlatButton.secondary("Quitar festivo", "remove");
    private final Notice notice = new Notice("form-notice", Form.WIDTH);
    private final Submission submission = new Submission(notice, this::refresh, add, remove);
    private final Listing<Holiday> listing = new Listing<>("holidays", "Todavía no hay festivos.",
            holiday -> List.of(DateField.textOf(holiday.date()), holiday.name()), "Fecha", "Nombre");
    private final HolidayInteraction holidays;

    HolidaySection(HolidayInteraction holidays) {
        super("Festivos");
        this.holidays = holidays;
        arrange("Suspenden los turnos ordinarios. Las guardias se mantienen.", listing.withActions(remove), new Form("Nuevo festivo")
                .field("Fecha", date)
                .field("Nombre", name)
                .actions(add)
                .item(notice));
        add.addActionListener(event -> submission.run(() -> holidays.add(new Holiday(date.date(), name.getText())), "Festivo añadido.", this::clear));
        name.addActionListener(event -> add.doClick());
        remove.addActionListener(event -> submission.run(() -> holidays.remove(listing.selected()), "Festivo quitado.", () -> {}));
    }

    @Override
    void refresh() {
        listing.load(holidays.findAll());
    }

    private void clear() {
        date.setText("");
        name.setText("");
    }
}
