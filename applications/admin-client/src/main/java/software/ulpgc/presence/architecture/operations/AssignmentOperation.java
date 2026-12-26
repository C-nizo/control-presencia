package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.model.AssignedSchedule;
import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.SavedSchedule;
import software.ulpgc.presence.architecture.ports.in.AssignmentInteraction;
import software.ulpgc.presence.architecture.ports.out.AssignmentService;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static java.util.stream.Collectors.toMap;

public class AssignmentOperation implements AssignmentInteraction {
    private final AssignmentService assignments;
    private final ScheduleService schedules;

    public AssignmentOperation(AssignmentService assignments, ScheduleService schedules) {
        this.assignments = assignments;
        this.schedules = schedules;
    }

    @Override
    public CompletableFuture<List<AssignedSchedule>> findOf(DirectoryEntry employee) {
        return assignments.findOf(employee.id()).thenCombine(schedules.findAll(), this::named);
    }

    @Override
    public CompletableFuture<Void> assign(DirectoryEntry employee, SavedSchedule schedule, Period period) {
        return assignments.assign(employee.id(), schedule.id(), period);
    }

    @Override
    public CompletableFuture<Void> end(AssignedSchedule assigned, LocalDate date) {
        return assignments.end(assigned.assignment().id(), date);
    }

    private List<AssignedSchedule> named(List<Assignment> found, List<SavedSchedule> saved) {
        Map<String, String> names = saved.stream().collect(toMap(SavedSchedule::id, schedule -> schedule.schedule().name()));
        return found.stream()
                .sorted(Comparator.comparing(assignment -> assignment.period().from()))
                .map(assignment -> new AssignedSchedule(assignment, names.get(assignment.scheduleId())))
                .toList();
    }
}
