package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.ClockingRecorder;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventSerializer;

import java.time.Clock;

public class RegisterClockingOperation implements Operation {
    private final ClockingRecorder recorder;
    private final EventSerializer serializer;
    private final Clock clock;

    public RegisterClockingOperation(ClockingRecorder recorder, EventSerializer serializer, Clock clock) {
        this.recorder = recorder;
        this.serializer = serializer;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        if (input.get("ts").isPresent()) throw new OperationException(Failure.INVALID_REQUEST);
        Clocking clocking = RequestedClocking.in(input, clock.instant(), Clocking.Origin.DEVICE);
        return Output.created(serializer.serialize(recorder.record(clocking)));
    }
}
