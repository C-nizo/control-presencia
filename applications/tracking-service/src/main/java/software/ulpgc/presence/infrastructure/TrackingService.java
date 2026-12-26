package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.ClockingRecorder;
import software.ulpgc.presence.architecture.operations.ListEventsOperation;
import software.ulpgc.presence.architecture.operations.RegisterClockingOperation;
import software.ulpgc.presence.architecture.operations.RegisterManualClockingOperation;
import software.ulpgc.presence.architecture.operations.RetrieveStateOperation;
import software.ulpgc.presence.architecture.ports.out.BuildingService;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.presence.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.presence.infrastructure.adapters.out.JsonEventSerializer;

import java.time.Clock;

public class TrackingService {
    private final String nodeId;
    private final EventStore events;
    private final EmployeeService employees;
    private final BuildingService buildings;
    private final Clock clock;

    public TrackingService(String nodeId, EventStore events, EmployeeService employees, BuildingService buildings, Clock clock) {
        this.nodeId = nodeId;
        this.events = events;
        this.employees = employees;
        this.buildings = buildings;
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
        JsonEventSerializer serializer = new JsonEventSerializer();
        ClockingRecorder recorder = new ClockingRecorder(employees, buildings, events);
        routes.post("/tracking/events", OperationEndPoint.use(new RegisterClockingOperation(recorder, serializer, clock))::execute);
        routes.post("/tracking/events/manual", OperationEndPoint.use(new RegisterManualClockingOperation(recorder, serializer, clock))::execute);
        routes.get("/tracking/employees/{employeeId}/state", OperationEndPoint.use(new RetrieveStateOperation(employees, events, serializer))::execute);
        routes.get("/tracking/employees/{employeeId}/events", OperationEndPoint.use(new ListEventsOperation(employees, events, serializer))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
