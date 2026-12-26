package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.CycleDay;
import software.ulpgc.presence.architecture.model.SchedulePlan;
import software.ulpgc.presence.architecture.model.TimeSlot;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import static java.util.stream.Collectors.joining;

class ScheduleText {
    private static final Locale SPANISH = Locale.of("es", "ES");

    private ScheduleText() {
    }

    static String nameOf(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, SPANISH);
    }

    static String initialOf(DayOfWeek day) {
        return day.getDisplayName(TextStyle.NARROW, SPANISH);
    }

    static String nameOf(CycleDay.Type type) {
        return switch (type) {
            case REGULAR -> "Ordinario";
            case GUARD -> "Guardia";
            case REST -> "Descanso";
        };
    }

    static String typeOf(SchedulePlan plan) {
        return switch (plan) {
            case SchedulePlan.Continuous ignored -> "Corrido";
            case SchedulePlan.Split ignored -> "Partido";
            case SchedulePlan.Rotating ignored -> "Turnos y guardias";
        };
    }

    static String describe(SchedulePlan plan) {
        return switch (plan) {
            case SchedulePlan.Continuous weekly -> daysOf(weekly.workdays()) + " · " + textOf(weekly.slot());
            case SchedulePlan.Split weekly -> daysOf(weekly.workdays()) + " · " + weekly.slots().stream().map(ScheduleText::textOf).collect(joining(" y "));
            case SchedulePlan.Rotating rotating -> "Ciclo de " + rotating.cycle().size() + " días desde el " + DateField.textOf(rotating.cycleStart())
                    + ": " + rotating.cycle().stream().map(ScheduleText::textOf).collect(joining(", "));
        };
    }

    private static String daysOf(List<DayOfWeek> days) {
        return days.stream().map(ScheduleText::initialOf).collect(joining(" "));
    }

    private static String textOf(CycleDay day) {
        return nameOf(day.type()).toLowerCase() + day.slot().map(slot -> " " + textOf(slot)).orElse("");
    }

    private static String textOf(TimeSlot slot) {
        return slot.start() + "–" + slot.end();
    }
}
