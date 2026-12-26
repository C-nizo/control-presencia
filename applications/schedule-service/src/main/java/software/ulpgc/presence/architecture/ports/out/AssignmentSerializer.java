package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.Assignment;

import java.util.List;

public interface AssignmentSerializer {
    String serialize(Assignment assignment);
    String serialize(List<Assignment> assignments);
}
