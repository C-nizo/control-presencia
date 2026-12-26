package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.in.AdminInteractions;
import software.ulpgc.presence.architecture.ports.out.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class FakeServices {
    public final FakeDirectory employees = new FakeDirectory();
    public final FakeDirectory buildings = new FakeDirectory();
    public final List<SavedSchedule> schedules = new ArrayList<>();
    public final List<Assignment> assignments = new ArrayList<>();
    public final List<Holiday> holidays = new ArrayList<>();
    public final List<TrackingEvent> events = new ArrayList<>();
    public Optional<Failure> writeFailure = Optional.empty();
    public Optional<Failure> readFailure = Optional.empty();
    public boolean loseConfirmation = false;
    public int clockings = 0;

    public AdminInteractions interactions() {
        FakeSchedules scheduleService = new FakeSchedules();
        return new AdminInteractions(
                new DirectoryOperation(employees),
                new DirectoryOperation(buildings),
                new ScheduleOperation(scheduleService),
                new AssignmentOperation(new FakeAssignments(), scheduleService),
                new HolidayOperation(new FakeHolidays()),
                new ManualClockingOperation(new FakeTracking())
        );
    }

    private <T> CompletableFuture<T> read(Supplier<T> value) {
        return readFailure.<CompletableFuture<T>>map(FakeServices::failed).orElseGet(() -> CompletableFuture.completedFuture(value.get()));
    }

    private <T> CompletableFuture<T> write(Supplier<T> change) {
        if (writeFailure.isPresent()) return failed(writeFailure.get());
        T result = change.get();
        return loseConfirmation ? failed(Failure.NO_RESPONSE) : CompletableFuture.completedFuture(result);
    }

    private static <T> CompletableFuture<T> failed(Failure failure) {
        return CompletableFuture.failedFuture(new ServiceException(failure));
    }

    public class FakeDirectory implements Directory {
        public final List<DirectoryEntry> entries = new ArrayList<>();

        @Override
        public CompletableFuture<List<DirectoryEntry>> findAll() {
            return read(() -> List.copyOf(entries));
        }

        @Override
        public CompletableFuture<Void> add(String id, String name) {
            return write(() -> {
                entries.add(new DirectoryEntry(id, name, true));
                return null;
            });
        }

        @Override
        public CompletableFuture<Void> deactivate(String id) {
            return write(() -> {
                entries.replaceAll(entry -> entry.id().equals(id) ? new DirectoryEntry(id, entry.name(), false) : entry);
                return null;
            });
        }
    }

    private class FakeSchedules implements ScheduleService {
        @Override
        public CompletableFuture<List<SavedSchedule>> findAll() {
            return read(() -> List.copyOf(schedules));
        }

        @Override
        public CompletableFuture<Void> add(Schedule schedule) {
            return write(() -> {
                schedules.add(new SavedSchedule("s" + (schedules.size() + 1), schedule));
                return null;
            });
        }
    }

    private class FakeAssignments implements AssignmentService {
        @Override
        public CompletableFuture<List<Assignment>> findOf(String employeeId) {
            return read(() -> List.copyOf(assignments));
        }

        @Override
        public CompletableFuture<Void> assign(String employeeId, String scheduleId, Period period) {
            return write(() -> {
                assignments.add(new Assignment("a" + (assignments.size() + 1), scheduleId, period));
                return null;
            });
        }

        @Override
        public CompletableFuture<Void> end(String assignmentId, LocalDate date) {
            return write(() -> {
                assignments.replaceAll(assignment -> assignment.id().equals(assignmentId)
                        ? new Assignment(assignmentId, assignment.scheduleId(), new Period(assignment.period().from(), Optional.of(date)))
                        : assignment);
                return null;
            });
        }
    }

    private class FakeHolidays implements HolidayService {
        @Override
        public CompletableFuture<List<Holiday>> findAll() {
            return read(() -> List.copyOf(holidays));
        }

        @Override
        public CompletableFuture<Void> add(Holiday holiday) {
            return write(() -> {
                holidays.add(holiday);
                return null;
            });
        }

        @Override
        public CompletableFuture<Void> remove(Holiday holiday) {
            return write(() -> {
                holidays.remove(holiday);
                return null;
            });
        }
    }

    private class FakeTracking implements TrackingService {
        @Override
        public CompletableFuture<EmployeeTrack> findTrack(String employeeId) {
            return read(() -> new EmployeeTrack(employeeId, List.copyOf(events)));
        }

        @Override
        public CompletableFuture<TrackingEvent> record(String employeeId, Clocking clocking) {
            clockings++;
            return write(() -> {
                events.add(new TrackingEvent(events.size() + 1, clocking));
                return events.getLast();
            });
        }
    }
}
