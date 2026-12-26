package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.BuildingSerializer;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

public class ListBuildingsOperation implements Operation {
    private final BuildingStore buildings;
    private final BuildingSerializer serializer;

    public ListBuildingsOperation(BuildingStore buildings, BuildingSerializer serializer) {
        this.buildings = buildings;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(buildings.findAll()));
    }
}
