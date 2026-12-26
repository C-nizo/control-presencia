package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.model.ExpectedShift;

import java.util.List;

public interface ExpectedShiftSerializer {
    String serialize(List<ExpectedShift> shifts);
}
