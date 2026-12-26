package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Building;

import java.util.List;

public interface BuildingSerializer {
    String serialize(Building building);
    String serialize(List<Building> buildings);
}
