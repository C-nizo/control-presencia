package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EventHistory;
import software.ulpgc.presence.architecture.model.TrackingEvent;

public interface EventStore {
    boolean add(TrackingEvent event);
    EventHistory findHistoryOf(EmployeeId employee);
}
