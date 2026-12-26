package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.operations.ListEventsOperation;
import software.ulpgc.presence.architecture.operations.ListIncidentsOperation;
import software.ulpgc.presence.architecture.operations.RetrieveStatusOperation;
import software.ulpgc.presence.architecture.operations.SummarizePresenceOperation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.presence.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.presence.infrastructure.adapters.out.JsonPresenceSerializer;

public class PresenceService {
    private final String nodeId;
    private final EventStore events;
    private final PresenceEvaluator evaluator;

    public PresenceService(String nodeId, EventStore events, PresenceEvaluator evaluator) {
        this.nodeId = nodeId;
        this.events = events;
        this.evaluator = evaluator;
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
        JsonPresenceSerializer serializer = new JsonPresenceSerializer();
        routes.get("/presence/{employeeId}/status", OperationEndPoint.use(new RetrieveStatusOperation(events, evaluator, serializer))::execute);
        routes.get("/presence/{employeeId}/summary", OperationEndPoint.use(new SummarizePresenceOperation(events, evaluator, serializer))::execute);
        routes.get("/presence/{employeeId}/incidents", OperationEndPoint.use(new ListIncidentsOperation(events, evaluator, serializer))::execute);
        routes.get("/presence/{employeeId}/events", OperationEndPoint.use(new ListEventsOperation(events, evaluator, serializer))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
