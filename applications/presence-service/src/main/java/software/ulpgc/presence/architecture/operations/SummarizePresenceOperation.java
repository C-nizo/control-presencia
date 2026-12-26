package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;
import software.ulpgc.presence.architecture.ports.out.PresenceSerializer;

public class SummarizePresenceOperation implements Operation {
    private final EventStore events;
    private final PresenceEvaluator evaluator;
    private final JustificationStore justifications;
    private final PresenceSerializer serializer;

    public SummarizePresenceOperation(EventStore events, PresenceEvaluator evaluator, JustificationStore justifications, PresenceSerializer serializer) {
        this.events = events;
        this.evaluator = evaluator;
        this.justifications = justifications;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        EventHistory history = events.findHistoryOf(new EmployeeId(input.require("employeeId")));
        return Output.ok(serializer.serialize(evaluator.report(history, RequestedPeriod.in(input)), justifications.findOf(history.employee()), history.isComplete()));
    }
}
