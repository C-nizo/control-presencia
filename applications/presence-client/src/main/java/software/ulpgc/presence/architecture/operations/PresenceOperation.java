package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.in.PresenceInteraction;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.PresenceService;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class PresenceOperation implements PresenceInteraction {
    private final EmployeeService employees;
    private final PresenceService presence;

    public PresenceOperation(EmployeeService employees, PresenceService presence) {
        this.employees = employees;
        this.presence = presence;
    }

    @Override
    public CompletableFuture<List<Employee>> findEmployees() {
        return employees.findAll().thenApply(found -> found.stream().sorted(Comparator.comparing(Employee::id)).toList());
    }

    @Override
    public CompletableFuture<Answer<PresenceStatus>> findStatus(Employee employee) {
        return presence.findStatus(employee.id());
    }

    @Override
    public CompletableFuture<Answer<PresenceReport>> findReport(PresenceQuery query) {
        return presence.findReport(query.employee().id(), query.period());
    }

    @Override
    public CompletableFuture<Answer<List<Incident>>> findIncidents(PresenceQuery query, IncidentFilter filter) {
        return presence.findIncidents(query.employee().id(), query.period(), filter);
    }

    @Override
    public CompletableFuture<Answer<List<TrackingEvent>>> findEvents(PresenceQuery query) {
        return presence.findEvents(query.employee().id(), query.period());
    }

    @Override
    public CompletableFuture<Void> justify(Employee employee, Incident incident, String reason) {
        if (incident.isJustified()) return CompletableFuture.failedFuture(new ServiceException(Failure.INCIDENT_ALREADY_JUSTIFIED));
        return presence.justify(employee.id(), incident, reason.strip());
    }
}
