package software.ulpgc.presence.architecture.domain.rules;

import software.ulpgc.presence.architecture.domain.IncidentRule;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.util.stream.Stream;

public class UnplannedWorkRule implements IncidentRule {
    private final Duration tolerance;

    public UnplannedWorkRule(Duration tolerance) {
        this.tolerance = tolerance;
    }

    @Override
    public Stream<Incident> incidentsIn(Workday workday) {
        return workday.staysOutsideShifts().stream()
                .filter(stay -> stay.duration().compareTo(tolerance) > 0)
                .map(stay -> new Incident(IncidentType.UNPLANNED_WORK, workday.date(), stay.entry(), stay.duration()));
    }
}
