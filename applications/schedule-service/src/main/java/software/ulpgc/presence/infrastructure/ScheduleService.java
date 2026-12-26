package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.domain.ExpectedShiftCalculator;
import software.ulpgc.presence.architecture.domain.ScheduleAssigner;
import software.ulpgc.presence.architecture.domain.ShiftPlanner;
import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.operations.*;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;
import software.ulpgc.presence.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.presence.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.presence.infrastructure.adapters.out.JsonAssignmentSerializer;
import software.ulpgc.presence.infrastructure.adapters.out.JsonExpectedShiftSerializer;
import software.ulpgc.presence.infrastructure.adapters.out.JsonHolidaySerializer;
import software.ulpgc.presence.infrastructure.adapters.out.JsonScheduleSerializer;

import java.time.ZoneId;

public class ScheduleService {
    private final String nodeId;
    private final ScheduleStore schedules;
    private final AssignmentStore assignments;
    private final HolidayStore holidays;
    private final EmployeeService employees;
    private final ExpectedShiftCalculator calculator;

    public ScheduleService(String nodeId, ZoneId zone, ScheduleStore schedules, AssignmentStore assignments, HolidayStore holidays, EmployeeService employees) {
        this.nodeId = nodeId;
        this.schedules = schedules;
        this.assignments = assignments;
        this.holidays = holidays;
        this.employees = employees;
        this.calculator = new ExpectedShiftCalculator(new ShiftPlanner(zone), this::scheduleWith);
    }

    public Javalin createApp() {
        return Javalin.create(config -> {
            config.routes.before(context -> context.header("X-Node", nodeId));
            config.routes.get("/health", context -> context.result("OK"));
            addAssignmentOperations(config.routes);
            addHolidayOperations(config.routes);
            addScheduleOperations(config.routes);
            addFailures(config.routes, new FailureEndPoint());
        });
    }

    private void addAssignmentOperations(RoutesConfig routes) {
        JsonAssignmentSerializer serializer = new JsonAssignmentSerializer();
        routes.post("/schedules/assignments", endPoint(new AssignScheduleOperation(employees, assignments, new ScheduleAssigner(calculator), serializer))::execute);
        routes.get("/schedules/assignments", endPoint(new ListAssignmentsOperation(assignments, serializer))::execute);
        routes.put("/schedules/assignments/{assignmentId}/end", endPoint(new EndAssignmentOperation(assignments, serializer))::execute);
        Operation expectedShifts = new CalculateExpectedShiftsOperation(employees, assignments, holidays, calculator, new JsonExpectedShiftSerializer());
        routes.get("/schedules/expected", endPoint(expectedShifts)::execute);
    }

    private void addHolidayOperations(RoutesConfig routes) {
        JsonHolidaySerializer serializer = new JsonHolidaySerializer();
        routes.post("/schedules/holidays", endPoint(new AddHolidayOperation(holidays, serializer))::execute);
        routes.get("/schedules/holidays", endPoint(new ListHolidaysOperation(holidays, serializer))::execute);
        routes.delete("/schedules/holidays/{date}", endPoint(new RemoveHolidayOperation(holidays))::execute);
    }

    private void addScheduleOperations(RoutesConfig routes) {
        JsonScheduleSerializer serializer = new JsonScheduleSerializer();
        routes.post("/schedules", endPoint(new CreateScheduleOperation(schedules, serializer, serializer))::execute);
        routes.get("/schedules", endPoint(new ListSchedulesOperation(schedules, serializer))::execute);
        routes.get("/schedules/{scheduleId}", endPoint(new RetrieveScheduleOperation(schedules, serializer))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }

    private OperationEndPoint endPoint(Operation operation) {
        return OperationEndPoint.use(operation);
    }

    private NamedSchedule scheduleWith(ScheduleId id) {
        return schedules.find(id).orElseThrow(() -> new OperationException(Failure.SCHEDULE_NOT_FOUND));
    }
}
