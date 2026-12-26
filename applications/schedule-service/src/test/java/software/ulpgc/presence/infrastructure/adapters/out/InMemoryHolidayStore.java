package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;

public class InMemoryHolidayStore implements HolidayStore {
    private final ConcurrentSkipListMap<LocalDate, Holiday> holidays = new ConcurrentSkipListMap<>();

    @Override
    public boolean add(Holiday holiday) {
        return holidays.putIfAbsent(holiday.date(), holiday) == null;
    }

    @Override
    public boolean remove(LocalDate date) {
        return holidays.remove(date) != null;
    }

    @Override
    public List<Holiday> findAll() {
        return List.copyOf(holidays.values());
    }
}
