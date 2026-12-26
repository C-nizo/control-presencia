package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.HolidaySerializer;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

public class ListHolidaysOperation implements Operation {
    private final HolidayStore holidays;
    private final HolidaySerializer serializer;

    public ListHolidaysOperation(HolidayStore holidays, HolidaySerializer serializer) {
        this.holidays = holidays;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(holidays.findAll()));
    }
}
