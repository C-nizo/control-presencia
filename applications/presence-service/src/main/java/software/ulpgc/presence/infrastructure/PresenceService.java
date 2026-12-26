package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.IncidentJustifier;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.operations.JustifyIncidentOperation;
import software.ulpgc.presence.architecture.operations.ListEventsOperation;
import software.ulpgc.presence.architecture.operations.ListIncidentsOperation;
import software.ulpgc.presence.architecture.operations.RetrieveStatusOperation;
import software.ulpgc.presence.architecture.operations.SummarizePresenceOperation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;
import software.ulpgc.presence.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.presence.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.presence.infrastructure.adapters.out.JsonPresenceSerializer;

import java.time.Clock;

public class PresenceService {
    private final String nodeId;
    private final EventStore events;
    private final JustificationStore justifications;
    private final PresenceEvaluator evaluator;
    private final Clock clock;

    public PresenceService(String nodeId, EventStore events, JustificationStore justifications, PresenceEvaluator evaluator, Clock clock) {
        this.nodeId = nodeId;
        this.events = events;
        this.justifications = justifications;
        this.evaluator = evaluator;
        this.clock = clock;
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
        IncidentJustifier justifier = new IncidentJustifier(evaluator, justifications);
        routes.get("/presence/{employeeId}/status", OperationEndPoint.use(new RetrieveStatusOperation(events, evaluator, serializer))::execute);
        routes.get("/presence/{employeeId}/summary", OperationEndPoint.use(new SummarizePresenceOperation(events, evaluator, justifications, serializer))::execute);
        routes.get("/presence/{employeeId}/incidents", OperationEndPoint.use(new ListIncidentsOperation(events, evaluator, justifications, serializer))::execute);
        routes.get("/presence/{employeeId}/events", OperationEndPoint.use(new ListEventsOperation(events, evaluator, serializer))::execute);
        routes.post("/presence/{employeeId}/justifications", OperationEndPoint.use(new JustifyIncidentOperation(events, justifier, serializer, clock))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
