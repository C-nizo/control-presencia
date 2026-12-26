package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;

public interface ScheduleDeserializer {
    NamedSchedule deserialize(ScheduleId id, String text);
}
