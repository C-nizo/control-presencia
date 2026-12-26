package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryBuildingStore implements BuildingStore {
    private final Map<BuildingId, Building> buildings = new ConcurrentHashMap<>();

    @Override
    public boolean add(Building building) {
        return buildings.putIfAbsent(building.id(), building) == null;
    }

    @Override
    public Optional<Building> find(BuildingId id) {
        return Optional.ofNullable(buildings.get(id));
    }

    @Override
    public List<Building> findAll() {
        return buildings.values().stream().sorted(Comparator.comparing(building -> building.id().value())).toList();
    }

    @Override
    public boolean deactivate(BuildingId id) {
        return buildings.computeIfPresent(id, (key, building) -> new Building(key, building.name(), false)) != null;
    }
}
