package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.NamedSchedule;

import java.util.List;

public interface ScheduleSerializer {
    String serialize(NamedSchedule schedule);
    String serialize(List<NamedSchedule> schedules);
}
