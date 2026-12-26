package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.EventRecorder;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.model.TrackingEventId;
import software.ulpgc.presence.architecture.ports.in.Operation;

import java.time.DateTimeException;
import java.time.Instant;

public class RecordEventOperation implements Operation {
    private final EventRecorder recorder;

    public RecordEventOperation(EventRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public Output execute(Input input) {
        recorder.record(eventIn(input));
        return Output.noContent();
    }

    private TrackingEvent eventIn(Input input) {
        try {
            return new TrackingEvent(
                    new TrackingEventId(input.require("id")),
                    new EmployeeId(input.require("employeeId")),
                    new BuildingId(input.require("buildingId")),
                    Integer.parseInt(input.require("sequence")),
                    Instant.parse(input.require("ts")),
                    TrackingEvent.Type.valueOf(input.require("type")),
                    TrackingEvent.Origin.valueOf(input.require("origin"))
            );
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
