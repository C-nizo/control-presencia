package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.ClockingRecorder;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventSerializer;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;

public class RegisterManualClockingOperation implements Operation {
    private final ClockingRecorder recorder;
    private final EventSerializer serializer;
    private final Clock clock;

    public RegisterManualClockingOperation(ClockingRecorder recorder, EventSerializer serializer, Clock clock) {
        this.recorder = recorder;
        this.serializer = serializer;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        Clocking clocking = RequestedClocking.in(input, instantIn(input), Clocking.Origin.MANUAL);
        if (clocking.ts().isAfter(clock.instant())) throw new OperationException(Failure.EVENT_IN_FUTURE);
        return Output.created(serializer.serialize(recorder.record(clocking)));
    }

    private Instant instantIn(Input input) {
        try {
            return Instant.parse(input.require("ts"));
        } catch (DateTimeException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
