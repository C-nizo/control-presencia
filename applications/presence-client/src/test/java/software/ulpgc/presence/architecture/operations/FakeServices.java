package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;
import software.ulpgc.presence.architecture.ports.out.PresenceService;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class FakeServices implements EmployeeService, PresenceService {
    public static final Instant JUSTIFIED_AT = Instant.parse("2027-01-07T12:00:00Z");
    public final List<Employee> employees = new ArrayList<>();
    public final Map<String, List<Incident>> incidents = new HashMap<>();
    public final List<TrackingEvent> events = new ArrayList<>();
    public final List<String> requests = new ArrayList<>();
    public Optional<Failure> failure = Optional.empty();
    public Optional<Failure> failureAfterJustifying = Optional.empty();
    public CompletableFuture<Void> delay = CompletableFuture.completedFuture(null);
    public boolean complete = true;

    public PresenceOperation interaction() {
        return new PresenceOperation(this, this);
    }

    @Override
    public CompletableFuture<List<Employee>> findAll() {
        return answer(List.copyOf(employees));
    }

    @Override
    public CompletableFuture<Answer<PresenceStatus>> findStatus(String employeeId) {
        return answer(new Answer<>(PresenceStatus.PRESENT, complete));
    }

    @Override
    public CompletableFuture<Answer<PresenceReport>> findReport(String employeeId, Period period) {
        requests.add("report " + employeeId + " " + period.from() + " " + period.to());
        Hours hours = new Hours(Duration.ofHours(8), Duration.ofMinutes(460), Duration.ofMinutes(-20));
        DayReport day = new DayReport(period.from(), true, hours, incidentsOf(employeeId));
        return answer(new Answer<>(new PresenceReport(hours, List.of(day)), complete));
    }

    @Override
    public CompletableFuture<Answer<List<Incident>>> findIncidents(String employeeId, Period period, IncidentFilter filter) {
        return answer(new Answer<>(incidentsOf(employeeId).stream()
                .filter(incident -> filter.type().map(incident.type()::equals).orElse(true))
                .filter(incident -> filter.justified().map(justified -> justified == incident.isJustified()).orElse(true))
                .toList(), complete));
    }

    @Override
    public CompletableFuture<Answer<List<TrackingEvent>>> findEvents(String employeeId, Period period) {
        return answer(new Answer<>(List.copyOf(events), complete));
    }

    @Override
    public CompletableFuture<Void> justify(String employeeId, Incident incident, String reason) {
        requests.add("justify " + employeeId + " " + incident.type() + " " + reason);
        if (failure.isPresent()) return answer(null);
        Justification justification = new Justification(reason, JUSTIFIED_AT);
        incidents.get(employeeId).replaceAll(saved -> saved.equals(incident) ? justified(saved, justification) : saved);
        return failureAfterJustifying.<CompletableFuture<Void>>map(this::failed).orElseGet(() -> answer(null));
    }

    private List<Incident> incidentsOf(String employeeId) {
        return List.copyOf(incidents.getOrDefault(employeeId, List.of()));
    }

    private Incident justified(Incident incident, Justification justification) {
        return new Incident(incident.type(), incident.date(), incident.start(), incident.duration(), Optional.of(justification));
    }

    private <T> CompletableFuture<T> answer(T value) {
        return failure.<CompletableFuture<T>>map(this::failed).orElseGet(() -> delay.thenApply(ready -> value));
    }

    private <T> CompletableFuture<T> failed(Failure reason) {
        return CompletableFuture.failedFuture(new ServiceException(reason));
    }
}
