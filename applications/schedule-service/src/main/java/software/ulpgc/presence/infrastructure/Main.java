package software.ulpgc.presence.infrastructure;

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
    static void main(String[] args) throws IOException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        SqliteDatabase database = SqliteDatabase.at(Path.of(configuration.database()));
        new ScheduleService(
                configuration.node(),
                ZoneId.of(configuration.zone()),
                new SqliteScheduleStore(database),
                new SqliteAssignmentStore(database),
                new SqliteHolidayStore(database),
                new HttpEmployeeService(HttpClient.newHttpClient(), configuration.employeeServiceUrl())
        ).createApp().start(configuration.port());
    }
}
