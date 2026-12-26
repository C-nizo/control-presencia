package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.infrastructure.adapters.out.HttpBuildingService;
import software.ulpgc.presence.infrastructure.adapters.out.HttpEmployeeService;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;

public class Main {
    static void main(String[] args) throws IOException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        HttpClient client = HttpClient.newHttpClient();
        new TrackingService(
                configuration.node(),
                SqliteEventStore.at(Path.of(configuration.database())),
                new HttpEmployeeService(client, configuration.employeeServiceUrl()),
                new HttpBuildingService(client, configuration.buildingServiceUrl()),
                Clock.systemUTC()
        ).createApp().start(configuration.port());
    }
}
