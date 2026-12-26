package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.model.Schedule;
import software.ulpgc.presence.architecture.ports.in.ScheduleInteraction;

import javax.swing.JCheckBox;
import javax.swing.JTextField;
import java.awt.Font;
import java.time.LocalDate;
import java.util.List;

class ScheduleSection extends Section {
    private final JTextField name = Theme.field(new JTextField(), "name");
    private final Selector<PlanEditor> type = new Selector<>("type", PlanEditor::title);
    private final JCheckBox worksOnHolidays = new JCheckBox("Trabaja también en festivos");
    private final FlatButton add = FlatButton.primary("Crear horario", "add");
    private final Notice notice = new Notice("form-notice", Form.WIDTH);
    private final Submission submission = new Submission(notice, this::refresh, add);
    private final Listing<SavedSchedule> listing = new Listing<>("schedules", "Todavía no hay horarios.",
            ScheduleSection::cellsOf, "Nombre", "Tipo", "Turnos", "Festivos");
    private final ScheduleInteraction schedules;
    private final List<PlanEditor> editors;

    ScheduleSection(ScheduleInteraction schedules, LocalDate today) {
        super("Horarios");
        this.schedules = schedules;
        this.editors = PlanEditors.all(today);
        worksOnHolidays.setName("works-on-holidays");
        worksOnHolidays.setFont(Theme.font(Font.PLAIN, 14));
        worksOnHolidays.setOpaque(false);
        type.showChoices(editors);
        type.addActionListener(event -> showSelectedEditor());
        type.setSelectedIndex(0);
        Form form = new Form("Nuevo horario").field("Nombre", name).field("Tipo", type);
        editors.forEach(form::item);
        arrange("Turnos que se pueden asignar a los empleados.", listing, form
                .hint("Si la hora final no es posterior a la inicial, el turno termina al día siguiente.")
                .item(worksOnHolidays)
                .actions(add)
                .item(notice));
        add.addActionListener(event -> submission.run(() -> schedules.add(schedule()), "Horario creado.", () -> name.setText("")));
    }

    @Override
    void refresh() {
        listing.load(schedules.findAll());
    }

    private Schedule schedule() {
        return new Schedule(name.getText(), worksOnHolidays.isSelected(), type.selected().orElseThrow().plan());
    }

    private void showSelectedEditor() {
        editors.forEach(editor -> editor.setVisible(type.selected().filter(editor::equals).isPresent()));
    }

    private static List<String> cellsOf(SavedSchedule saved) {
        Schedule schedule = saved.schedule();
        return List.of(
                schedule.name(),
                ScheduleText.typeOf(schedule.plan()),
                ScheduleText.describe(schedule.plan()),
                schedule.worksOnHolidays() ? "Trabaja" : "Descansa"
        );
    }
}
