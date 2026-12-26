package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.infrastructure.adapters.out.SqliteEmployeeStore;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

public class Main {
    static void main(String[] args) throws IOException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        new EmployeeService(configuration.node(), SqliteEmployeeStore.at(Path.of(configuration.database())), Clock.systemUTC())
                .createApp()
                .start(configuration.port());
    }
}
