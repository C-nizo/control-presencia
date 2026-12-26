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
        private final SlotFields morning = new SlotFields("morning", "09:00", "13:00");
        private final SlotFields afternoon = new SlotFields("afternoon", "16:00", "20:00");

        Split() {
            super("Partido");
            add(column(Theme.labelFor("Días laborables", days), days, Theme.labelFor("Primer tramo", morning), morning,
                    Theme.labelFor("Segundo tramo", afternoon), afternoon));
        }

        @Override
        SchedulePlan plan() {
            return new SchedulePlan.Split(days.selectedDays(), List.of(morning.slot(), afternoon.slot()));
        }
    }

    private static class Rotating extends PlanEditor {
        private final DateField start;
        private final CycleEditor cycle = new CycleEditor();

        Rotating(LocalDate today) {
            super("Turnos y guardias");
            start = new DateField("cycle-start").with(today);
            add(column(Theme.labelFor("Primer día del ciclo", start), start, Theme.labelFor("Días del ciclo, que se repite", cycle), cycle));
        }

        @Override
        SchedulePlan plan() {
            return new SchedulePlan.Rotating(start.date(), cycle.cycle());
        }
    }
}
