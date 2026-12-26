package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.operations.DeactivateBuildingOperation;
import software.ulpgc.presence.architecture.operations.ListBuildingsOperation;
import software.ulpgc.presence.architecture.operations.RegisterBuildingOperation;
import software.ulpgc.presence.architecture.operations.RetrieveBuildingOperation;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;
import software.ulpgc.presence.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.presence.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.presence.infrastructure.adapters.out.JsonBuildingSerializer;

public class BuildingService {
    private final String nodeId;
    private final BuildingStore buildings;

    public BuildingService(String nodeId, BuildingStore buildings) {
        this.nodeId = nodeId;
        this.buildings = buildings;
    }

    public Javalin createApp() {
        return Javalin.create(config -> {
            config.routes.before(context -> context.header("X-Node", nodeId));
            config.routes.get("/health", context -> context.result("OK"));
            addOperations(config.routes);
            addFailures(config.routes, new FailureEndPoint());
        });
    }

    private void addOperations(RoutesConfig routes) {
        JsonBuildingSerializer serializer = new JsonBuildingSerializer();
        routes.post("/buildings", OperationEndPoint.use(new RegisterBuildingOperation(buildings, serializer))::execute);
        routes.get("/buildings", OperationEndPoint.use(new ListBuildingsOperation(buildings, serializer))::execute);
        routes.get("/buildings/{buildingId}", OperationEndPoint.use(new RetrieveBuildingOperation(buildings, serializer))::execute);
        routes.delete("/buildings/{buildingId}", OperationEndPoint.use(new DeactivateBuildingOperation(buildings))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
