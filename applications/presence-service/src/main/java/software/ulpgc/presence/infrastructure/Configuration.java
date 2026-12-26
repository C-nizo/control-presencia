package software.ulpgc.presence.infrastructure;

import com.google.gson.Gson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

record Configuration(int port, String node, String database, String zone, int toleranceMinutes, String scheduleServiceUrl, String brokerUrl, String consulUrl) {
    static Configuration from(Path file) throws IOException {
        return new Gson().fromJson(Files.readString(file), Configuration.class);
    }
}
