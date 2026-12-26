package software.ulpgc.presence.architecture.model;

public record Schedule(String name, boolean worksOnHolidays, SchedulePlan plan) {
}
