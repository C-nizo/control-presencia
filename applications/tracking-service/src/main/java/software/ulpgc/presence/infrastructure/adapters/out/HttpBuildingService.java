package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.ports.out.BuildingService;

import java.net.http.HttpClient;
import java.util.Optional;

public class HttpBuildingService implements BuildingService {
    private final JsonServiceClient client;

    public HttpBuildingService(HttpClient client, String baseUrl) {
        this.client = new JsonServiceClient(client, baseUrl + "/buildings");
    }

    @Override
    public Optional<Building> find(BuildingId id) {
        return client.find(id.value(), BuildingResponse.class)
                .filter(response -> id.value().equals(response.id))
                .map(response -> new Building(id, response.active));
    }

    private record BuildingResponse(String id, boolean active) {
    }
}
