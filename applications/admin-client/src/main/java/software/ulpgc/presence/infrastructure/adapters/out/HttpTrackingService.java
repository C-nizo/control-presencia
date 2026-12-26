package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.TrackingService;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HttpTrackingService implements TrackingService {
    private final JsonHttpClient client;

    public HttpTrackingService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<EmployeeTrack> findTrack(String employeeId) {
        return client.send("GET", "/tracking/employees/" + employeeId + "/events", EventsResponse.class)
                .thenApply(response -> new EmployeeTrack(employeeId, response.toEvents()));
    }

    @Override
    public CompletableFuture<TrackingEvent> record(String employeeId, Clocking clocking) {
        ClockingRequest request = new ClockingRequest(employeeId, clocking.buildingId(), clocking.ts().toString(), clocking.type());
        return client.send("POST", "/tracking/events/manual", request, EventResponse.class).thenApply(EventResponse::toEvent);
    }

    private record ClockingRequest(String employeeId, String buildingId, String ts, Clocking.Type type) {
    }

    private record EventsResponse(List<EventResponse> events) {
        List<TrackingEvent> toEvents() {
            return events.stream().map(EventResponse::toEvent).sorted(Comparator.comparingInt(TrackingEvent::sequence)).toList();
        }
    }

    private record EventResponse(int sequence, String buildingId, String ts, String type, String origin) {
        TrackingEvent toEvent() {
            Clocking clocking = new Clocking(buildingId, Instant.parse(ts), Clocking.Type.valueOf(type), Clocking.Origin.valueOf(origin));
            return new TrackingEvent(sequence, clocking);
        }
    }
}
