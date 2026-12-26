package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.BuildingSerializer;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

public class RegisterBuildingOperation implements Operation {
    private final BuildingStore buildings;
    private final BuildingSerializer serializer;

    public RegisterBuildingOperation(BuildingStore buildings, BuildingSerializer serializer) {
        this.buildings = buildings;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Building building = buildingIn(input);
        if (!buildings.add(building)) throw new OperationException(Failure.BUILDING_ALREADY_EXISTS);
        return Output.created(serializer.serialize(building));
    }

    private Building buildingIn(Input input) {
        String id = input.require("id");
        String name = input.require("name");
        try {
            return Building.registered(id, name);
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
