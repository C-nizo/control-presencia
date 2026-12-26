package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryScheduleStore implements ScheduleStore {
    private final List<NamedSchedule> schedules = new CopyOnWriteArrayList<>();

    @Override
    public void add(NamedSchedule schedule) {
        schedules.add(schedule);
    }

    @Override
    public Optional<NamedSchedule> find(ScheduleId id) {
        return schedules.stream().filter(schedule -> schedule.id().equals(id)).findFirst();
    }

    @Override
    public List<NamedSchedule> findAll() {
        return List.copyOf(schedules);
    }
}
