package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.IncidentJustifier;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.PresenceSerializer;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;

public class JustifyIncidentOperation implements Operation {
    private final EventStore events;
    private final IncidentJustifier justifier;
    private final PresenceSerializer serializer;

    public JustifyIncidentOperation(EventStore events, IncidentJustifier justifier, PresenceSerializer serializer) {
        this.events = events;
        this.justifier = justifier;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        EmployeeId employee = new EmployeeId(input.require("employeeId"));
        try {
            return Output.created(serializer.serialize(justifier.justify(events.findHistoryOf(employee), incidentIn(input), input.require("reason"))));
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    private Incident incidentIn(Input input) {
        return new Incident(
                IncidentType.valueOf(input.require("type")),
                RequestedPeriod.dateOf(input.require("date")),
                Instant.parse(input.require("start")),
                Duration.parse(input.require("duration"))
        );
    }
}
