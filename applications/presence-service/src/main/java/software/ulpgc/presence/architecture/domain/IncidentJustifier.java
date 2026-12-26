package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;

import java.time.Clock;

public class IncidentJustifier {
    private final PresenceEvaluator evaluator;
    private final JustificationStore justifications;
    private final Clock clock;

    public IncidentJustifier(PresenceEvaluator evaluator, JustificationStore justifications, Clock clock) {
        this.evaluator = evaluator;
        this.justifications = justifications;
        this.clock = clock;
    }

    public Justification justify(EventHistory history, Incident incident, String reason) {
        Justification justification = new Justification(history.employee(), incident, reason, clock.instant());
        if (!isCurrent(history, incident)) throw new OperationException(Failure.INCIDENT_NOT_FOUND);
        if (!justifications.add(justification)) throw new OperationException(Failure.INCIDENT_ALREADY_JUSTIFIED);
        return justification;
    }

    private boolean isCurrent(EventHistory history, Incident incident) {
        return evaluator.report(history, new Period(incident.date(), incident.date())).incidents().contains(incident);
    }
}
