package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;

import java.util.List;
import java.util.Optional;

public interface BuildingStore {
    boolean add(Building building);
    Optional<Building> find(BuildingId id);
    List<Building> findAll();
    boolean deactivate(BuildingId id);
}
