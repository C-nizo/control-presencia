package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.SchedulePlan;

import javax.swing.Box;
import java.awt.Component;
import java.time.LocalDate;
import java.util.List;

class PlanEditors {
    private PlanEditors() {
    }

    static List<PlanEditor> all(LocalDate today) {
        return List.of(new Continuous(), new Split(), new Rotating(today));
    }

    private static Box column(Component... components) {
        Box column = Box.createVerticalBox();
        for (Component component : components) {
            column.add(component);
            column.add(Box.createVerticalStrut(6));
        }
        return column;
    }

    private static class Continuous extends PlanEditor {
        private final DayPicker days = new DayPicker();
        private final SlotFields slot = new SlotFields("slot", "08:00", "16:00");

        Continuous() {
            super("Corrido");
            add(column(Theme.labelFor("Días laborables", days), days, Theme.labelFor("Horas", slot), slot));
        }

        @Override
        SchedulePlan plan() {
            return new SchedulePlan.Continuous(days.selectedDays(), slot.slot());
        }
    }

    private static class Split extends PlanEditor {
        private final DayPicker days = new DayPicker();
        private final RowsEditor<SlotFields> slots = new RowsEditor<>("slot", "Añadir tramo", 2, Split::slotFields);

        Split() {
            super("Partido");
            add(column(Theme.labelFor("Días laborables", days), days, Theme.labelFor("Tramos", slots), slots));
        }

        @Override
        SchedulePlan plan() {
            return new SchedulePlan.Split(days.selectedDays(), slots.rows().stream().map(SlotFields::slot).toList());
        }

        private static SlotFields slotFields(int number) {
            return switch (number) {
                case 1 -> new SlotFields("slot-1", "09:00", "13:00");
                case 2 -> new SlotFields("slot-2", "16:00", "20:00");
                default -> new SlotFields("slot-" + number, "", "");
            };
        }
    }

    private static class Rotating extends PlanEditor {
        private final DateField start;
        private final RowsEditor<CycleDayFields> cycle = new RowsEditor<>("day", "Añadir día", 1, CycleDayFields::new);

        Rotating(LocalDate today) {
            super("Turnos y guardias");
            start = new DateField("cycle-start").with(today);
            add(column(Theme.labelFor("Primer día del ciclo", start), start, Theme.labelFor("Días del ciclo, que se repite", cycle), cycle));
        }

        @Override
        SchedulePlan plan() {
            return new SchedulePlan.Rotating(start.date(), cycle.rows().stream().map(CycleDayFields::day).toList());
        }
    }
}
