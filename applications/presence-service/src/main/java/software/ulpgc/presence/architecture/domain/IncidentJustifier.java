package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;

public class IncidentJustifier {
    private final PresenceEvaluator evaluator;
    private final JustificationStore justifications;

    public IncidentJustifier(PresenceEvaluator evaluator, JustificationStore justifications) {
        this.evaluator = evaluator;
        this.justifications = justifications;
    }

    public void justify(EventHistory history, Justification justification) {
        if (!isCurrent(history, justification.incident())) throw new OperationException(Failure.INCIDENT_NOT_FOUND);
        if (!justifications.add(justification)) throw new OperationException(Failure.INCIDENT_ALREADY_JUSTIFIED);
    }

    private boolean isCurrent(EventHistory history, Incident incident) {
        return evaluator.report(history, new Period(incident.date(), incident.date())).incidents().contains(incident);
    }
}
