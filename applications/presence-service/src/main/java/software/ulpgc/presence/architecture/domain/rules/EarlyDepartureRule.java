package software.ulpgc.presence.architecture.domain.rules;

import software.ulpgc.presence.architecture.domain.IncidentRule;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Stay;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

public class EarlyDepartureRule implements IncidentRule {
    private final Duration tolerance;

    public EarlyDepartureRule(Duration tolerance) {
        this.tolerance = tolerance;
    }

    @Override
    public Stream<Incident> incidentsIn(Workday workday) {
        return workday.finishedShifts().stream().flatMap(shift -> lastExitDuring(shift, workday)
                .filter(exit -> Duration.between(exit, shift.end()).compareTo(tolerance) > 0)
                .map(exit -> new Incident(IncidentType.EARLY_DEPARTURE, workday.date(), exit, Duration.between(exit, shift.end()))));
    }

    private Stream<Instant> lastExitDuring(ExpectedShift shift, Workday workday) {
        List<Stay> stays = workday.staysDuring(shift);
        return stays.isEmpty() ? Stream.empty() : stays.getLast().exit().stream();
    }
}
