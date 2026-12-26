package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.architecture.domain.EventRecorder;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.operations.RecordEventOperation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.ActiveMqEventSubscriber;
import software.ulpgc.presence.infrastructure.adapters.out.HttpScheduleService;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

public class Main {
    static void main(String[] args) throws IOException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        EventStore events = SqliteEventStore.at(Path.of(configuration.database()));
        new PresenceService(configuration.node(), events, evaluatorFor(configuration)).createApp().start(configuration.port());
        subscriberFor(configuration, events).subscribe();
    }

    private static PresenceEvaluator evaluatorFor(Configuration configuration) {
        return new PresenceEvaluator(
                new HttpScheduleService(HttpClient.newHttpClient(), configuration.scheduleServiceUrl()),
                ZoneId.of(configuration.zone()),
                Duration.ofMinutes(configuration.toleranceMinutes()),
                Clock.systemUTC()
        );
    }

    private static ActiveMqEventSubscriber subscriberFor(Configuration configuration, EventStore events) {
        return new ActiveMqEventSubscriber(
                configuration.brokerUrl(),
                System.getenv("BROKER_USER"),
                System.getenv("BROKER_PASSWORD"),
                new RecordEventOperation(new EventRecorder(events))
        );
    }
}
