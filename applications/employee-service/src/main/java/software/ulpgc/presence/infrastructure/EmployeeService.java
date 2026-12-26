package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.operations.DeactivateEmployeeOperation;
import software.ulpgc.presence.architecture.operations.ListEmployeesOperation;
import software.ulpgc.presence.architecture.operations.RegisterEmployeeOperation;
import software.ulpgc.presence.architecture.operations.RetrieveEmployeeOperation;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;
import software.ulpgc.presence.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.presence.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.presence.infrastructure.adapters.out.JsonEmployeeSerializer;

import java.time.Clock;

public class EmployeeService {
    private final String nodeId;
    private final EmployeeStore employees;
    private final Clock clock;

    public EmployeeService(String nodeId, EmployeeStore employees, Clock clock) {
        this.nodeId = nodeId;
        this.employees = employees;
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
        JsonEmployeeSerializer serializer = new JsonEmployeeSerializer();
        routes.post("/employees", OperationEndPoint.use(new RegisterEmployeeOperation(employees, serializer))::execute);
        routes.get("/employees", OperationEndPoint.use(new ListEmployeesOperation(employees, serializer))::execute);
        routes.get("/employees/{employeeId}", OperationEndPoint.use(new RetrieveEmployeeOperation(employees, serializer))::execute);
        routes.delete("/employees/{employeeId}", OperationEndPoint.use(new DeactivateEmployeeOperation(employees, clock))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
