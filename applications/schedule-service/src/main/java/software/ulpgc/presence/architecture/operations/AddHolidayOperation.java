package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.HolidaySerializer;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

import java.time.LocalDate;

public class AddHolidayOperation implements Operation {
    private final HolidayStore holidays;
    private final HolidaySerializer serializer;

    public AddHolidayOperation(HolidayStore holidays, HolidaySerializer serializer) {
        this.holidays = holidays;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Holiday holiday = holidayIn(input);
        if (!holidays.add(holiday)) throw new OperationException(Failure.HOLIDAY_ALREADY_EXISTS);
        return Output.created(serializer.serialize(holiday));
    }

    private Holiday holidayIn(Input input) {
        LocalDate date = RequestedDate.in(input, "date");
        String name = input.require("name");
        try {
            return new Holiday(date, name);
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
