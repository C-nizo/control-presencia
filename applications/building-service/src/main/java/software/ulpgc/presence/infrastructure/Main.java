package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.infrastructure.adapters.out.SqliteBuildingStore;

import java.io.IOException;
import java.nio.file.Path;

public class Main {
    static void main(String[] args) throws IOException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        new BuildingService(configuration.node(), SqliteBuildingStore.at(Path.of(configuration.database())))
                .createApp()
                .start(configuration.port());
    }
}
