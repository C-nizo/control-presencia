package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.AssignmentHistory;
import software.ulpgc.presence.architecture.domain.ExpectedShiftCalculator;
import software.ulpgc.presence.architecture.domain.HolidayCalendar;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.ExpectedShiftSerializer;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

import java.util.List;

public class CalculateExpectedShiftsOperation implements Operation {
    private static final int MAXIMUM_DAYS = 400;
    private final EmployeeService employees;
    private final AssignmentStore assignments;
    private final HolidayStore holidays;
    private final ExpectedShiftCalculator calculator;
    private final ExpectedShiftSerializer serializer;

    public CalculateExpectedShiftsOperation(EmployeeService employees, AssignmentStore assignments, HolidayStore holidays,
                                            ExpectedShiftCalculator calculator, ExpectedShiftSerializer serializer) {
        this.employees = employees;
        this.assignments = assignments;
        this.holidays = holidays;
        this.calculator = calculator;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        EmployeeId id = new EmployeeId(input.require("employeeId"));
        Period period = RequestedDate.closedPeriodIn(input);
        if (period.contains(period.start().plusDays(MAXIMUM_DAYS))) throw new OperationException(Failure.INVALID_REQUEST);
        Employee employee = RequestedEmployee.with(id, employees);
        return Output.ok(serializer.serialize(employee.requiredShiftsIn(assignedShifts(id, period))));
    }

    private List<ExpectedShift> assignedShifts(EmployeeId id, Period period) {
        AssignmentHistory history = new AssignmentHistory(assignments.findOf(id));
        return calculator.shiftsIn(period, history, new HolidayCalendar(holidays.findAll()));
    }
}
