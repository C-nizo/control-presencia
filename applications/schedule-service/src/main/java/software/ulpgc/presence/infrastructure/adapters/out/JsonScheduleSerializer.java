package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.ScheduleDeserializer;
import software.ulpgc.presence.architecture.ports.out.ScheduleSerializer;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.stream.Collectors.toSet;

public class JsonScheduleSerializer implements ScheduleSerializer, ScheduleDeserializer {
    private static final String REST = "REST";
    private final Gson gson = new Gson();

    @Override
    public String serialize(NamedSchedule schedule) {
        return gson.toJson(viewOf(schedule));
    }

    @Override
    public String serialize(List<NamedSchedule> schedules) {
        return gson.toJson(Map.of("schedules", schedules.stream().map(this::viewOf).toList()));
    }

    @Override
    public NamedSchedule deserialize(ScheduleId id, String text) {
        try {
            ScheduleView view = required(gson.fromJson(text, ScheduleView.class));
            return new NamedSchedule(id, required(view.name), view.worksOnHolidays, scheduleIn(view));
        } catch (JsonParseException | DateTimeException e) {
            throw new IllegalArgumentException("Invalid schedule", e);
        }
    }

    private ScheduleView viewOf(NamedSchedule named) {
        return switch (named.schedule()) {
            case ContinuousSchedule schedule -> weekly(named, "CONTINUOUS", schedule.workdays(), List.of(schedule.slot()));
            case SplitSchedule schedule -> weekly(named, "SPLIT", schedule.workdays(), schedule.slots());
            case RotatingSchedule schedule -> rotating(named, schedule);
        };
    }

    private ScheduleView weekly(NamedSchedule named, String type, Workdays workdays, List<TimeSlot> slots) {
        return new ScheduleView(
                named.id().value(), named.name(), type, named.worksOnHolidays(),
                workdays.days().stream().sorted().map(DayOfWeek::name).toList(),
                slots.stream().map(slot -> new SlotView(slot.start().toString(), slot.end().toString())).toList(),
                null, null
        );
    }

    private ScheduleView rotating(NamedSchedule named, RotatingSchedule schedule) {
        return new ScheduleView(
                named.id().value(), named.name(), "ROTATING", named.worksOnHolidays(),
                null, null,
                schedule.cycleStart().toString(), schedule.cycle().stream().map(this::viewOf).toList()
        );
    }

    private CycleDayView viewOf(CycleDay day) {
        return day.shifts().stream().findFirst()
                .map(shift -> new CycleDayView(shift.type().name(), shift.slot().start().toString(), shift.slot().end().toString()))
                .orElseGet(() -> new CycleDayView(REST, null, null));
    }

    private Schedule scheduleIn(ScheduleView view) {
        return switch (required(view.type)) {
            case "CONTINUOUS" -> new ContinuousSchedule(workdaysIn(view), onlySlotIn(view));
            case "SPLIT" -> new SplitSchedule(workdaysIn(view), slotsIn(view));
            case "ROTATING" -> new RotatingSchedule(LocalDate.parse(required(view.cycleStart)), required(view.cycle).stream().map(this::cycleDayIn).toList());
            default -> throw new IllegalArgumentException("Unknown schedule type");
        };
    }

    private Workdays workdaysIn(ScheduleView view) {
        return new Workdays(required(view.workdays).stream().map(day -> DayOfWeek.valueOf(required(day))).collect(toSet()));
    }

    private TimeSlot onlySlotIn(ScheduleView view) {
        List<TimeSlot> slots = slotsIn(view);
        if (slots.size() != 1) throw new IllegalArgumentException("A continuous schedule has one time slot");
        return slots.getFirst();
    }

    private List<TimeSlot> slotsIn(ScheduleView view) {
        return required(view.slots).stream().map(this::required).map(slot -> slotBetween(slot.start, slot.end)).toList();
    }

    private CycleDay cycleDayIn(CycleDayView day) {
        String type = required(required(day).type);
        return type.equals(REST) ? CycleDay.rest() : CycleDay.with(new Shift(ShiftType.valueOf(type), slotBetween(day.start, day.end)));
    }

    private TimeSlot slotBetween(String start, String end) {
        return TimeSlot.between(required(start), required(end));
    }

    private <T> T required(T value) {
        return Optional.ofNullable(value).orElseThrow(() -> new IllegalArgumentException("Missing schedule data"));
    }

    private record ScheduleView(String id, String name, String type, boolean worksOnHolidays,
                                List<String> workdays, List<SlotView> slots, String cycleStart, List<CycleDayView> cycle) {
    }

    private record SlotView(String start, String end) {
    }

    private record CycleDayView(String type, String start, String end) {
    }
}
