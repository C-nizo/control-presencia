package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.in.Operation.Input;

import java.time.Instant;

class RequestedClocking {
    static Clocking in(Input input, Instant ts, Clocking.Origin origin) {
        return new Clocking(
                new EmployeeId(input.require("employeeId")),
                new BuildingId(input.require("buildingId")),
                ts,
                typeIn(input),
                origin
        );
    }

    private static Clocking.Type typeIn(Input input) {
        try {
            return Clocking.Type.valueOf(input.require("type"));
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
