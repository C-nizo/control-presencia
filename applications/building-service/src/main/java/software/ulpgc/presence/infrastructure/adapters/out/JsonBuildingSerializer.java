package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.ports.out.BuildingSerializer;

import java.util.List;
import java.util.Map;

public class JsonBuildingSerializer implements BuildingSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Building building) {
        return gson.toJson(BuildingView.of(building));
    }

    @Override
    public String serialize(List<Building> buildings) {
        return gson.toJson(Map.of("buildings", buildings.stream().map(BuildingView::of).toList()));
    }

    private record BuildingView(String id, String name, boolean active) {
        static BuildingView of(Building building) {
            return new BuildingView(building.id().value(), building.name().value(), building.active());
        }
    }
}
