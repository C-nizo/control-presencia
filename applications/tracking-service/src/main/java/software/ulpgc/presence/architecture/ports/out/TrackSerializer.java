package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.EmployeeTrack;

public interface TrackSerializer {
    String serialize(EmployeeTrack track);
}
