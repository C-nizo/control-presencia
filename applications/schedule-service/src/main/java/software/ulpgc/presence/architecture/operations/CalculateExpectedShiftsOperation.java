package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.AssignmentHistory;
import software.ulpgc.presence.architecture.domain.ExpectedShiftCalculator;
import software.ulpgc.presence.architecture.domain.HolidayCalendar;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;
import software.ulpgc.presence.architecture.ports.out.ExpectedShiftSerializer;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

public class CalculateExpectedShiftsOperation implements Operation {
    private static final int MAXIMUM_DAYS = 400;
    private final AssignmentStore assignments;
    private final HolidayStore holidays;
    private final ExpectedShiftCalculator calculator;
    private final ExpectedShiftSerializer serializer;

    public CalculateExpectedShiftsOperation(AssignmentStore assignments, HolidayStore holidays, ExpectedShiftCalculator calculator, ExpectedShiftSerializer serializer) {
        this.assignments = assignments;
        this.holidays = holidays;
        this.calculator = calculator;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        EmployeeId employee = new EmployeeId(input.require("employeeId"));
        Period period = RequestedDate.closedPeriodIn(input);
        if (period.contains(period.start().plusDays(MAXIMUM_DAYS))) throw new OperationException(Failure.INVALID_REQUEST);
        AssignmentHistory history = new AssignmentHistory(assignments.findOf(employee));
        return Output.ok(serializer.serialize(calculator.shiftsIn(period, history, new HolidayCalendar(holidays.findAll()))));
    }
}
