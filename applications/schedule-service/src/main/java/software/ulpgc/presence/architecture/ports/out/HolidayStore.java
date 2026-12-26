package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Holiday;

import java.time.LocalDate;
import java.util.List;

public interface HolidayStore {
    boolean add(Holiday holiday);
    boolean remove(LocalDate date);
    List<Holiday> findAll();
}
