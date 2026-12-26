package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.IncidentJustifier;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.PresenceSerializer;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;

public class JustifyIncidentOperation implements Operation {
    private final EventStore events;
    private final IncidentJustifier justifier;
    private final PresenceSerializer serializer;
    private final Clock clock;

    public JustifyIncidentOperation(EventStore events, IncidentJustifier justifier, PresenceSerializer serializer, Clock clock) {
        this.events = events;
        this.justifier = justifier;
        this.serializer = serializer;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        Justification justification = justificationIn(input);
        justifier.justify(events.findHistoryOf(justification.employee()), justification);
        return Output.created(serializer.serialize(justification));
    }

    private Justification justificationIn(Input input) {
        try {
            return new Justification(new EmployeeId(input.require("employeeId")), incidentIn(input), input.require("reason"), clock.instant());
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
