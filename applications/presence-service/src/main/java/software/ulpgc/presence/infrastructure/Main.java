package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import software.ulpgc.presence.architecture.domain.EventRecorder;
import software.ulpgc.presence.architecture.domain.PresenceEvaluator;
import software.ulpgc.presence.architecture.operations.RecordEventOperation;
import software.ulpgc.presence.architecture.ports.out.EventStore;
import software.ulpgc.presence.infrastructure.adapters.in.ActiveMqEventSubscriber;
import software.ulpgc.presence.infrastructure.adapters.out.ConsulServiceRegistrar;
import software.ulpgc.presence.infrastructure.adapters.out.HttpScheduleService;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteDatabase;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteEventStore;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteJustificationStore;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

public class Main {
    private static final String SERVICE_NAME = "presence-service";

    static void main(String[] args) throws IOException, InterruptedException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        Clock clock = Clock.systemUTC();
        SqliteDatabase database = SqliteDatabase.at(Path.of(configuration.database()));
        EventStore events = new SqliteEventStore(database);
        Javalin app = new PresenceService(configuration.node(), events, new SqliteJustificationStore(database), evaluatorFor(configuration, clock), clock)
                .createApp()
                .start(configuration.port());
        register(configuration, app);
        subscriberFor(configuration, events).subscribe();
    }

    private static void register(Configuration configuration, Javalin app) throws IOException, InterruptedException {
        try {
            new ConsulServiceRegistrar(configuration.consulUrl()).register(configuration.node(), SERVICE_NAME, configuration.port());
        } catch (IOException | InterruptedException | RuntimeException e) {
            app.stop();
            throw e;
        }
    }

    private static PresenceEvaluator evaluatorFor(Configuration configuration, Clock clock) {
        return new PresenceEvaluator(
                new HttpScheduleService(HttpClient.newHttpClient(), configuration.scheduleServiceUrl()),
                ZoneId.of(configuration.zone()),
                Duration.ofMinutes(configuration.toleranceMinutes()),
                clock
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
