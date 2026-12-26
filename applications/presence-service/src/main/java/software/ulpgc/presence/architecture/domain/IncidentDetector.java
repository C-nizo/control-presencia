package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.domain.rules.AbsenceRule;
import software.ulpgc.presence.architecture.domain.rules.EarlyDepartureRule;
import software.ulpgc.presence.architecture.domain.rules.LateArrivalRule;
import software.ulpgc.presence.architecture.domain.rules.MissingClockOutRule;
import software.ulpgc.presence.architecture.domain.rules.UnplannedWorkRule;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.Workday;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;

public class IncidentDetector {
    private final List<IncidentRule> rules;

    public IncidentDetector(List<IncidentRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public static IncidentDetector withTolerance(Duration tolerance) {
        return new IncidentDetector(List.of(
                new LateArrivalRule(tolerance),
                new EarlyDepartureRule(tolerance),
                new AbsenceRule(),
                new MissingClockOutRule(tolerance),
                new UnplannedWorkRule(tolerance)
        ));
    }

    public List<Incident> incidentsIn(Workday workday) {
        return rules.stream()
                .flatMap(rule -> rule.incidentsIn(workday))
                .sorted(Comparator.comparing(Incident::start))
                .toList();
    }
}
