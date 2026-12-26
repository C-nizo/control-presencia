package software.ulpgc.presence.architecture.model;

import java.time.Duration;

public record Hours(Duration expected, Duration worked, Duration deviation) {
}
