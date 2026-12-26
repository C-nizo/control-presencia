package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.ScheduleDeserializer;
import software.ulpgc.presence.architecture.ports.out.ScheduleSerializer;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;

public class CreateScheduleOperation implements Operation {
    private final ScheduleStore schedules;
    private final ScheduleDeserializer deserializer;
    private final ScheduleSerializer serializer;

    public CreateScheduleOperation(ScheduleStore schedules, ScheduleDeserializer deserializer, ScheduleSerializer serializer) {
        this.schedules = schedules;
        this.deserializer = deserializer;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        NamedSchedule schedule = scheduleIn(input);
        schedules.add(schedule);
        return Output.created(serializer.serialize(schedule));
    }

    private NamedSchedule scheduleIn(Input input) {
        try {
            return deserializer.deserialize(ScheduleId.random(), input.body());
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
