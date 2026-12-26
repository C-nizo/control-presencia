package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.BuildingSerializer;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

public class RetrieveBuildingOperation implements Operation {
    private final BuildingStore buildings;
    private final BuildingSerializer serializer;

    public RetrieveBuildingOperation(BuildingStore buildings, BuildingSerializer serializer) {
        this.buildings = buildings;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Building building = buildings.find(RequestedBuilding.idIn(input))
                .orElseThrow(() -> new OperationException(Failure.BUILDING_NOT_FOUND));
        return Output.ok(serializer.serialize(building));
    }
}
