package software.ulpgc.presence.architecture.domain.rules;

import software.ulpgc.presence.architecture.domain.IncidentRule;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Workday;

import java.util.stream.Stream;

public class AbsenceRule implements IncidentRule {
    @Override
    public Stream<Incident> incidentsIn(Workday workday) {
        return workday.finishedShifts().stream()
                .filter(shift -> workday.staysDuring(shift).isEmpty())
                .map(shift -> new Incident(IncidentType.ABSENCE, workday.date(), shift.start(), shift.duration()));
    }
}
