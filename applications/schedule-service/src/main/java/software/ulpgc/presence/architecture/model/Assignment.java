package software.ulpgc.presence.architecture.model;

import java.time.LocalDate;

public record Assignment(AssignmentId id, EmployeeId employee, ScheduleId schedule, Period period) {
    public Assignment closedOn(LocalDate date) {
        return new Assignment(id, employee, schedule, period.closedOn(date));
    }
}
