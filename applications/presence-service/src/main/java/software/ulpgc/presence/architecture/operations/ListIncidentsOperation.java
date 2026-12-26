package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Justifications;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;
import software.ulpgc.presence.architecture.ports.out.PresenceSerializer;

import java.util.List;
import java.util.function.Predicate;

public class ListIncidentsOperation implements Operation {
    private final EventStore events;
    private final PresenceEvaluator evaluator;
    private final JustificationStore justifications;
    private final PresenceSerializer serializer;

    public ListIncidentsOperation(EventStore events, PresenceEvaluator evaluator, JustificationStore justifications, PresenceSerializer serializer) {
        this.events = events;
        this.evaluator = evaluator;
        this.justifications = justifications;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Predicate<Incident> hasRequestedType = typeFilterIn(input);
        EventHistory history = events.findHistoryOf(new EmployeeId(input.require("employeeId")));
        Justifications saved = justifications.findOf(history.employee());
        List<Incident> incidents = evaluator.report(history, RequestedPeriod.in(input)).incidents().stream()
                .filter(hasRequestedType.and(justifiedFilterIn(input, saved)))
                .toList();
        return Output.ok(serializer.serializeIncidents(incidents, saved, history.isComplete()));
    }

    private Predicate<Incident> typeFilterIn(Input input) {
        return input.get("type").map(this::typeNamed).<Predicate<Incident>>map(type -> incident -> incident.type() == type).orElse(incident -> true);
    }

    private Predicate<Incident> justifiedFilterIn(Input input, Justifications saved) {
        return input.get("justified").map(this::flagIn).<Predicate<Incident>>map(justified -> incident -> saved.include(incident) == justified).orElse(incident -> true);
    }

    private IncidentType typeNamed(String name) {
        try {
            return IncidentType.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    private boolean flagIn(String text) {
        return switch (text) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new OperationException(Failure.INVALID_REQUEST);
        };
    }
}
