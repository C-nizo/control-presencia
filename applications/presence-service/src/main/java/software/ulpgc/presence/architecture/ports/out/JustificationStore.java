package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.model.Justifications;

public interface JustificationStore {
    boolean add(Justification justification);
    Justifications findOf(EmployeeId employee);
}
