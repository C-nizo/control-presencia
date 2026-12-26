package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;

import java.util.List;
import java.util.Optional;

public interface ScheduleStore {
    void add(NamedSchedule schedule);
    Optional<NamedSchedule> find(ScheduleId id);
    List<NamedSchedule> findAll();
}
