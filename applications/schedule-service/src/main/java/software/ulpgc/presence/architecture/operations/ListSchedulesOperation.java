package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.ScheduleSerializer;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;

public class ListSchedulesOperation implements Operation {
    private final ScheduleStore schedules;
    private final ScheduleSerializer serializer;

    public ListSchedulesOperation(ScheduleStore schedules, ScheduleSerializer serializer) {
        this.schedules = schedules;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(schedules.findAll()));
    }
}
