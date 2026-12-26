package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

public class DeactivateBuildingOperation implements Operation {
    private final BuildingStore buildings;

    public DeactivateBuildingOperation(BuildingStore buildings) {
        this.buildings = buildings;
    }

    @Override
    public Output execute(Input input) {
        if (!buildings.deactivate(RequestedBuilding.idIn(input))) throw new OperationException(Failure.BUILDING_NOT_FOUND);
        return Output.noContent();
    }
}
