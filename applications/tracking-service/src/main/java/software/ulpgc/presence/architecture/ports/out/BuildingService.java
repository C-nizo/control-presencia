package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;

import java.util.Optional;

public interface BuildingService {
    Optional<Building> find(BuildingId id);
}
