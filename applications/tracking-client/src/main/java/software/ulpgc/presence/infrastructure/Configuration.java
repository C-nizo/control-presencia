package software.ulpgc.presence.infrastructure;

import com.google.gson.Gson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

record Configuration(String buildingId, String servicesUrl) {
    static Configuration from(Path file) throws IOException {
        return new Gson().fromJson(Files.readString(file), Configuration.class);
    }
}
