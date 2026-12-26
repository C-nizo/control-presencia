package software.ulpgc.presence.architecture.model;

import java.util.List;
import java.util.Optional;

public record Justifications(List<Justification> all) {
    public Justifications {
        all = List.copyOf(all);
    }

    public Optional<Justification> of(Incident incident) {
        return all.stream().filter(justification -> justification.incident().equals(incident)).findFirst();
    }

    public boolean include(Incident incident) {
        return of(incident).isPresent();
    }
}
