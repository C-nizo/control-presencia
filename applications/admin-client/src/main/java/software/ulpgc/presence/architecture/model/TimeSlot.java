package software.ulpgc.presence.architecture.model;

import java.time.LocalTime;

public record TimeSlot(LocalTime start, LocalTime end) {
}
