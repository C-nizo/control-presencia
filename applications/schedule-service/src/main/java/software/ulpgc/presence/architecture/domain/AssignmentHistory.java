package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.Period;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public record AssignmentHistory(List<Assignment> assignments) {
    public AssignmentHistory {
        assignments = assignments.stream().sorted(Comparator.comparing(assignment -> assignment.period().start())).toList();
    }

    public AssignmentHistory with(Assignment assignment) {
        if (hasAnyIn(assignment.period())) throw new OperationException(Failure.ASSIGNMENT_OVERLAP);
        return new AssignmentHistory(Stream.concat(assignments.stream(), Stream.of(assignment)).toList());
    }

    public List<Assignment> validIn(Period period) {
        if (assignments.isEmpty()) throw new OperationException(Failure.NO_ASSIGNED_SCHEDULE);
        if (!hasAnyIn(period)) throw new OperationException(Failure.DATE_OUT_OF_ASSIGNMENT);
        return assignments.stream().filter(assignment -> assignment.period().overlaps(period)).toList();
    }

    private boolean hasAnyIn(Period period) {
        return assignments.stream().anyMatch(assignment -> assignment.period().overlaps(period));
    }
}
