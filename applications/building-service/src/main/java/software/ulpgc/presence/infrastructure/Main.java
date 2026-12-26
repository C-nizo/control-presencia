package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;
import software.ulpgc.presence.infrastructure.adapters.out.ConsulServiceRegistrar;
import software.ulpgc.presence.infrastructure.adapters.out.SqliteBuildingStore;

import java.io.IOException;
import java.nio.file.Path;

public class Main {
    private static final String SERVICE_NAME = "building-service";

    static void main(String[] args) throws IOException, InterruptedException {
        Configuration configuration = Configuration.from(Path.of(args[0]));
        Javalin app = new BuildingService(configuration.node(), SqliteBuildingStore.at(Path.of(configuration.database())))
                .createApp()
                .start(configuration.port());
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
