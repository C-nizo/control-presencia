package software.ulpgc.presence.architecture.domain.rules;

import software.ulpgc.presence.architecture.domain.IncidentRule;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.util.stream.Stream;

public class MissingClockOutRule implements IncidentRule {
    private final Duration tolerance;

    public MissingClockOutRule(Duration tolerance) {
        this.tolerance = tolerance;
    }

    @Override
    public Stream<Incident> incidentsIn(Workday workday) {
        return workday.lastShiftEnd()
                .filter(end -> workday.observedAt().isAfter(end.plus(tolerance)))
                .flatMap(end -> workday.openStay())
                .map(stay -> new Incident(IncidentType.MISSING_CLOCK_OUT, workday.date(), stay.entry(), Duration.ZERO))
                .stream();
    }
}
