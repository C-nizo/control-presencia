package software.ulpgc.presence.architecture.model;

public record NamedSchedule(ScheduleId id, String name, boolean worksOnHolidays, Schedule schedule) {
    private static final int MAXIMUM_LENGTH = 80;

    public NamedSchedule {
        name = name.strip();
        if (name.isEmpty() || name.length() > MAXIMUM_LENGTH) throw new IllegalArgumentException("Invalid schedule name");
    }
}
