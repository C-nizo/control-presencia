package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.TrackingService;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class HttpTrackingService implements TrackingService {
    private final JsonHttpClient client;

    public HttpTrackingService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<EmployeeTrack> findTrack(EmployeeId employee) {
        return client.send("GET", "/tracking/employees/" + employee.value() + "/state", StateResponse.class)
                .thenApply(state -> new EmployeeTrack(employee, Optional.ofNullable(state.lastEvent()).map(EventResponse::toEvent)));
    }

    @Override
    public CompletableFuture<TrackingEvent> record(EmployeeId employee, BuildingId building, TrackingEvent.Type type) {
        Map<String, String> clocking = Map.of("employeeId", employee.value(), "buildingId", building.value(), "type", type.name());
        return client.send("POST", "/tracking/events", clocking, EventResponse.class).thenApply(EventResponse::toEvent);
    }

    private record StateResponse(EventResponse lastEvent) {
    }

    private record EventResponse(int sequence, String buildingId, String ts, String type) {
        TrackingEvent toEvent() {
            return new TrackingEvent(sequence, new BuildingId(buildingId), Instant.parse(ts), TrackingEvent.Type.valueOf(type));
        }
    }
}
