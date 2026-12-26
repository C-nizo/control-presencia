package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.EventSerializer;
import software.ulpgc.presence.architecture.ports.out.EventStore;

public class ListEventsOperation implements Operation {
    private final EmployeeService employees;
    private final EventStore events;
    private final EventSerializer serializer;

    public ListEventsOperation(EmployeeService employees, EventStore events, EventSerializer serializer) {
        this.employees = employees;
        this.events = events;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(events.findOf(RequestedEmployee.idIn(input, employees))));
    }
}
