package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.BuildingService;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.EventStore;

public class ClockingRecorder {
    private final EmployeeService employees;
    private final BuildingService buildings;
    private final EventStore events;

    public ClockingRecorder(EmployeeService employees, BuildingService buildings, EventStore events) {
        this.employees = employees;
        this.buildings = buildings;
        this.events = events;
    }

    public TrackingEvent record(Clocking clocking) {
        Employee employee = employees.find(clocking.employee()).orElseThrow(() -> new OperationException(Failure.EMPLOYEE_NOT_FOUND));
        Building building = buildings.find(clocking.building()).orElseThrow(() -> new OperationException(Failure.BUILDING_NOT_FOUND));
        if (clocking.isEntry()) requireActive(employee, building, clocking);
        TrackingEvent event = new EmployeeTrack(events.findLastOf(employee.id())).next(clocking);
        if (!events.add(event)) throw new OperationException(Failure.TRACKING_CONFLICT);
        return event;
    }

    private void requireActive(Employee employee, Building building, Clocking clocking) {
        if (!employee.isActiveAt(clocking.ts())) throw new OperationException(Failure.EMPLOYEE_INACTIVE);
        if (!building.active()) throw new OperationException(Failure.BUILDING_INACTIVE);
    }
}
