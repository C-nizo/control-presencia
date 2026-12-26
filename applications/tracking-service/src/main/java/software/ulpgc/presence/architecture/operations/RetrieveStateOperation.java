package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.domain.EmployeeTrack;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.architecture.ports.out.TrackSerializer;

public class RetrieveStateOperation implements Operation {
    private final EmployeeService employees;
    private final EventStore events;
    private final TrackSerializer serializer;

    public RetrieveStateOperation(EmployeeService employees, EventStore events, TrackSerializer serializer) {
        this.employees = employees;
        this.events = events;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serialize(new EmployeeTrack(events.findLastOf(RequestedEmployee.idIn(input, employees)))));
    }
}
