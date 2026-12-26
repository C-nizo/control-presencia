package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.PresenceSerializer;

import java.util.List;
import java.util.function.Predicate;

public class ListIncidentsOperation implements Operation {
    private final EventStore events;
    private final PresenceEvaluator evaluator;
    private final PresenceSerializer serializer;

    public ListIncidentsOperation(EventStore events, PresenceEvaluator evaluator, PresenceSerializer serializer) {
        this.events = events;
        this.evaluator = evaluator;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Predicate<Incident> isRequested = filterIn(input);
        EventHistory history = events.findHistoryOf(new EmployeeId(input.require("employeeId")));
        List<Incident> incidents = evaluator.report(history, RequestedPeriod.in(input)).incidents().stream().filter(isRequested).toList();
        return Output.ok(serializer.serializeIncidents(incidents, history.isComplete()));
    }

    private Predicate<Incident> filterIn(Input input) {
        return input.get("type").map(this::typeNamed).<Predicate<Incident>>map(type -> incident -> incident.type() == type).orElse(incident -> true);
    }

    private IncidentType typeNamed(String name) {
        try {
            return IncidentType.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
