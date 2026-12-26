package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;

import java.util.List;

public interface ScheduleService {
    List<ExpectedShift> findShifts(EmployeeId employee, Period period);
}
