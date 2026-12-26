package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

public class RemoveHolidayOperation implements Operation {
    private final HolidayStore holidays;

    public RemoveHolidayOperation(HolidayStore holidays) {
        this.holidays = holidays;
    }

    @Override
    public Output execute(Input input) {
        if (!holidays.remove(RequestedDate.in(input, "date"))) throw new OperationException(Failure.HOLIDAY_NOT_FOUND);
        return Output.noContent();
    }
}
