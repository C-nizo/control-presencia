package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.AssignmentId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class InMemoryAssignmentStore implements AssignmentStore {
    private final List<Assignment> assignments = new ArrayList<>();

    @Override
    public synchronized boolean add(Assignment assignment, int previousAssignments) {
        return findOf(assignment.employee()).size() == previousAssignments && assignments.add(assignment);
    }

    @Override
    public synchronized void updatePeriod(Assignment updated) {
        assignments.replaceAll(assignment -> assignment.id().equals(updated.id()) ? updated : assignment);
    }

    @Override
    public synchronized Optional<Assignment> find(AssignmentId id) {
        return assignments.stream().filter(assignment -> assignment.id().equals(id)).findFirst();
    }

    @Override
    public synchronized List<Assignment> findOf(EmployeeId employee) {
        return assignments.stream()
                .filter(assignment -> assignment.employee().equals(employee))
                .sorted(Comparator.comparing(assignment -> assignment.period().start()))
                .toList();
    }
}
