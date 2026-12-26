package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.ports.in.Operation.Input;

class RequestedBuilding {
    static BuildingId idIn(Input input) {
        try {
            return new BuildingId(input.require("buildingId"));
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.BUILDING_NOT_FOUND);
        }
    }
}
