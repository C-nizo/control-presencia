package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.AssignmentId;
import software.ulpgc.presence.architecture.model.EmployeeId;

import java.util.List;
import java.util.Optional;

public interface AssignmentStore {
    boolean add(Assignment assignment, int previousAssignments);
    void updatePeriod(Assignment assignment);
    Optional<Assignment> find(AssignmentId id);
    List<Assignment> findOf(EmployeeId employee);
}
