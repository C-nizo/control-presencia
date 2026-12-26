package software.ulpgc.presence.architecture.domain.rules;

import software.ulpgc.presence.architecture.domain.IncidentRule;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Stay;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.util.stream.Stream;

public class LateArrivalRule implements IncidentRule {
    private final Duration tolerance;

    public LateArrivalRule(Duration tolerance) {
        this.tolerance = tolerance;
    }

    @Override
    public Stream<Incident> incidentsIn(Workday workday) {
        return workday.shifts().stream().flatMap(shift -> firstStayDuring(shift, workday)
                .map(stay -> Duration.between(shift.start(), stay.entry()))
                .filter(delay -> delay.compareTo(tolerance) > 0)
                .map(delay -> new Incident(IncidentType.LATE_ARRIVAL, workday.date(), shift.start(), delay)));
    }

    private Stream<Stay> firstStayDuring(ExpectedShift shift, Workday workday) {
        return workday.staysDuring(shift).stream().limit(1);
    }
}
