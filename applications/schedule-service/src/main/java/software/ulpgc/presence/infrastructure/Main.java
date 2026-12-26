package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import software.ulpgc.presence.infrastructure.adapters.out.ConsulServiceRegistrar;
import software.ulpgc.presence.infrastructure.adapters.out.HttpEmployeeService;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteAssignmentStore;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteDatabase;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteHolidayStore;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteScheduleStore;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.ZoneId;

public class Main {
    private static final String SERVICE_NAME = "schedule-service";

    static void main(String[] args) throws IOException, InterruptedException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        SqliteDatabase database = SqliteDatabase.at(Path.of(configuration.database()));
        Javalin app = new ScheduleService(
                configuration.node(),
                ZoneId.of(configuration.zone()),
                new SqliteScheduleStore(database),
                new SqliteAssignmentStore(database),
                new SqliteHolidayStore(database),
                new HttpEmployeeService(HttpClient.newHttpClient(), configuration.employeeServiceUrl())
        ).createApp().start(configuration.port());
        register(configuration, app);
    }

    private static void register(Configuration configuration, Javalin app) throws IOException, InterruptedException {
        try {
            new ConsulServiceRegistrar(configuration.consulUrl()).register(configuration.node(), SERVICE_NAME, configuration.port());
        } catch (IOException | InterruptedException | RuntimeException e) {
            app.stop();
            throw e;
        }
    }
}
