package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.PresenceService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class HttpPresenceService implements PresenceService {
    private final JsonHttpClient client;

    public HttpPresenceService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<Answer<PresenceStatus>> findStatus(String employeeId) {
        return client.send("GET", pathOf(employeeId, "status"), StatusResponse.class)
                .thenApply(response -> new Answer<>(PresenceStatus.valueOf(response.status()), response.complete()));
    }

    @Override
    public CompletableFuture<Answer<PresenceReport>> findReport(String employeeId, Period period) {
        return client.send("GET", pathOf(employeeId, "summary") + queryOf(period), SummaryResponse.class)
                .thenApply(response -> new Answer<>(response.toReport(), response.complete()));
    }

    @Override
    public CompletableFuture<Answer<List<Incident>>> findIncidents(String employeeId, Period period, IncidentFilter filter) {
        String type = filter.type().map(value -> "&type=" + value).orElse("");
        String justified = filter.justified().map(value -> "&justified=" + value).orElse("");
        return client.send("GET", pathOf(employeeId, "incidents") + queryOf(period) + type + justified, IncidentsResponse.class)
                .thenApply(response -> new Answer<>(incidentsIn(response.incidents()), response.complete()));
    }

    @Override
    public CompletableFuture<Answer<List<TrackingEvent>>> findEvents(String employeeId, Period period) {
        return client.send("GET", pathOf(employeeId, "events") + queryOf(period), EventsResponse.class)
                .thenApply(response -> new Answer<>(response.events().stream().map(EventResponse::toEvent).toList(), response.complete()));
    }

    @Override
    public CompletableFuture<Void> justify(String employeeId, Incident incident, String reason) {
        return client.send("POST", pathOf(employeeId, "justifications"), JustificationRequest.of(incident, reason), IncidentResponse.class)
                .thenAccept(saved -> {});
    }

    private static String pathOf(String employeeId, String resource) {
        return "/presence/" + employeeId + "/" + resource;
    }

    private static String queryOf(Period period) {
        return "?from=" + period.from() + "&to=" + period.to();
    }

    private static List<Incident> incidentsIn(List<IncidentResponse> incidents) {
        return incidents.stream().map(IncidentResponse::toIncident).toList();
    }

    private static Hours hoursOf(String expected, String worked, String deviation) {
        return new Hours(Duration.parse(expected), Duration.parse(worked), Duration.parse(deviation));
    }

    private record StatusResponse(boolean complete, String status) {
    }

    private record SummaryResponse(boolean complete, String expected, String worked, String deviation, List<DayResponse> days) {
        PresenceReport toReport() {
            return new PresenceReport(hoursOf(expected, worked, deviation), days.stream().map(DayResponse::toDay).toList());
        }
    }

    private record DayResponse(String date, boolean finished, String expected, String worked, String deviation, List<IncidentResponse> incidents) {
        DayReport toDay() {
            return new DayReport(LocalDate.parse(date), finished, hoursOf(expected, worked, deviation), incidentsIn(incidents));
        }
    }

    private record IncidentsResponse(boolean complete, List<IncidentResponse> incidents) {
    }

    private record IncidentResponse(String type, String date, String start, String duration, JustificationResponse justification) {
        Incident toIncident() {
            return new Incident(Incident.Type.valueOf(type), LocalDate.parse(date), Instant.parse(start), Duration.parse(duration),
                    Optional.ofNullable(justification).map(JustificationResponse::toJustification));
        }
    }

    private record JustificationResponse(String reason, String ts) {
        Justification toJustification() {
            return new Justification(reason, Instant.parse(ts));
        }
    }

    private record EventsResponse(boolean complete, List<EventResponse> events) {
    }

    private record EventResponse(String ts, String type, String buildingId, String origin) {
        TrackingEvent toEvent() {
            return new TrackingEvent(Instant.parse(ts), TrackingEvent.Type.valueOf(type), buildingId, TrackingEvent.Origin.valueOf(origin));
        }
    }

    private record JustificationRequest(String type, String date, String start, String duration, String reason) {
        static JustificationRequest of(Incident incident, String reason) {
            return new JustificationRequest(incident.type().name(), incident.date().toString(), incident.start().toString(), incident.duration().toString(), reason);
        }
    }
}
