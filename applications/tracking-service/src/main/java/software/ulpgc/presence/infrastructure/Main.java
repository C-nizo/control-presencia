package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.architecture.domain.PendingEventPublisher;
import software.ulpgc.presence.architecture.ports.out.EventPublisher;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.PublishingTimer;
import software.ulpgc.presence.infrastructure.adapters.out.ActiveMqEventPublisher;
import software.ulpgc.presence.infrastructure.adapters.out.HttpBuildingService;
import software.ulpgc.presence.infrastructure.adapters.out.HttpEmployeeService;
import software.ulpgc.presence.infrastructure.adapters.out.JsonEventSerializer;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;

public class Main {
    private static final Duration PUBLISHING_INTERVAL = Duration.ofSeconds(1);

    static void main(String[] args) throws IOException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        EventStore events = SqliteEventStore.at(Path.of(configuration.database()));
        new PublishingTimer(new PendingEventPublisher(events, publisherFor(configuration)), PUBLISHING_INTERVAL).start();
        serviceFor(configuration, events).createApp().start(configuration.port());
    }

    private static EventPublisher publisherFor(Configuration configuration) {
        return new ActiveMqEventPublisher(
                configuration.brokerUrl(),
                System.getenv("BROKER_USER"),
                System.getenv("BROKER_PASSWORD"),
                new JsonEventSerializer()
        );
    }

    private static TrackingService serviceFor(Configuration configuration, EventStore events) {
        HttpClient client = HttpClient.newHttpClient();
        return new TrackingService(
                configuration.node(),
                events,
                new HttpEmployeeService(client, configuration.employeeServiceUrl()),
                new HttpBuildingService(client, configuration.buildingServiceUrl()),
                Clock.systemUTC()
        );
    }
}
