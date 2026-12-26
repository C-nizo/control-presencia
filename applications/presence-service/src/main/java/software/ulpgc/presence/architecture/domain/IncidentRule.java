package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.Workday;

import java.util.stream.Stream;

public interface IncidentRule {
    Stream<Incident> incidentsIn(Workday workday);
}
