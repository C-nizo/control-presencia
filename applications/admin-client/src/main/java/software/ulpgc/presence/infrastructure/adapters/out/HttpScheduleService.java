package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.CycleDay;
import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.model.Schedule;
import software.ulpgc.presence.architecture.model.SchedulePlan;
import software.ulpgc.presence.architecture.model.TimeSlot;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class HttpScheduleService implements ScheduleService {
    private static final String SCHEDULES = "/schedules";
    private final JsonHttpClient client;

    public HttpScheduleService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<List<SavedSchedule>> findAll() {
        return client.send("GET", SCHEDULES, SchedulesResponse.class).thenApply(SchedulesResponse::toSchedules);
    }

    @Override
    public CompletableFuture<Void> add(Schedule schedule) {
        return client.send("POST", SCHEDULES, ScheduleView.of(schedule), ScheduleView.class).thenAccept(saved -> {});
    }

    private record SchedulesResponse(List<ScheduleView> schedules) {
        List<SavedSchedule> toSchedules() {
            return schedules.stream().map(ScheduleView::toSchedule).toList();
        }
    }

    private record ScheduleView(String id, String name, String type, boolean worksOnHolidays,
                                List<DayOfWeek> workdays, List<SlotView> slots, String cycleStart, List<CycleDayView> cycle) {
        static ScheduleView of(Schedule schedule) {
            return switch (schedule.plan()) {
                case SchedulePlan.Continuous plan -> weekly(schedule, "CONTINUOUS", plan.workdays(), List.of(plan.slot()));
                case SchedulePlan.Split plan -> weekly(schedule, "SPLIT", plan.workdays(), plan.slots());
                case SchedulePlan.Rotating plan -> rotating(schedule, plan);
            };
        }

        private static ScheduleView weekly(Schedule schedule, String type, List<DayOfWeek> workdays, List<TimeSlot> slots) {
            return new ScheduleView(null, schedule.name(), type, schedule.worksOnHolidays(), workdays, slots.stream().map(SlotView::of).toList(), null, null);
        }

        private static ScheduleView rotating(Schedule schedule, SchedulePlan.Rotating plan) {
            return new ScheduleView(null, schedule.name(), "ROTATING", schedule.worksOnHolidays(), null, null,
                    plan.cycleStart().toString(), plan.cycle().stream().map(CycleDayView::of).toList());
        }

        SavedSchedule toSchedule() {
            return new SavedSchedule(id, new Schedule(name, worksOnHolidays, plan()));
        }

        private SchedulePlan plan() {
            return switch (type) {
                case "CONTINUOUS" -> new SchedulePlan.Continuous(workdays, slots.getFirst().toSlot());
                case "SPLIT" -> new SchedulePlan.Split(workdays, slots.stream().map(SlotView::toSlot).toList());
                case "ROTATING" -> new SchedulePlan.Rotating(LocalDate.parse(cycleStart), cycle.stream().map(CycleDayView::toCycleDay).toList());
                default -> throw new IllegalArgumentException("Unknown schedule type");
            };
        }
    }

    private record SlotView(String start, String end) {
        static SlotView of(TimeSlot slot) {
            return new SlotView(slot.start().toString(), slot.end().toString());
        }

        TimeSlot toSlot() {
            return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
        }
    }

    private record CycleDayView(CycleDay.Type type, String start, String end) {
        static CycleDayView of(CycleDay day) {
            Optional<SlotView> slot = day.slot().map(SlotView::of);
            return new CycleDayView(day.type(), slot.map(SlotView::start).orElse(null), slot.map(SlotView::end).orElse(null));
        }

        CycleDay toCycleDay() {
            return type == CycleDay.Type.REST ? CycleDay.rest() : new CycleDay(type, Optional.of(new SlotView(start, end).toSlot()));
        }
    }
}
