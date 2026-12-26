package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.model.Justifications;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;

import java.util.ArrayList;
import java.util.List;

public class InMemoryJustificationStore implements JustificationStore {
    private final List<Justification> justifications = new ArrayList<>();

    @Override
    public synchronized boolean add(Justification justification) {
        return !findOf(justification.employee()).include(justification.incident()) && justifications.add(justification);
    }

    @Override
    public synchronized Justifications findOf(EmployeeId employee) {
        return new Justifications(justifications.stream().filter(justification -> justification.employee().equals(employee)).toList());
    }
}
