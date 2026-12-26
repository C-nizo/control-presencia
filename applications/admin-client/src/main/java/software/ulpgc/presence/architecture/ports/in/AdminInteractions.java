package software.ulpgc.presence.architecture.ports.in;

public record AdminInteractions(
        DirectoryInteraction employees,
        DirectoryInteraction buildings,
        ScheduleInteraction schedules,
        AssignmentInteraction assignments,
        HolidayInteraction holidays,
        ManualClockingInteraction clockings
) {
}
