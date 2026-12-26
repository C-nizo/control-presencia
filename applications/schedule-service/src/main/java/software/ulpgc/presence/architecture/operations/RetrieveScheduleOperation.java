package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.ScheduleSerializer;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;

public class RetrieveScheduleOperation implements Operation {
    private final ScheduleStore schedules;
    private final ScheduleSerializer serializer;

    public RetrieveScheduleOperation(ScheduleStore schedules, ScheduleSerializer serializer) {
        this.schedules = schedules;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        NamedSchedule schedule = schedules.find(new ScheduleId(input.require("scheduleId")))
                .orElseThrow(() -> new OperationException(Failure.SCHEDULE_NOT_FOUND));
        return Output.ok(serializer.serialize(schedule));
    }
}
