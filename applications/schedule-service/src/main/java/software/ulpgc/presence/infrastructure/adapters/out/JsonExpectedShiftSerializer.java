package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.ports.out.ExpectedShiftSerializer;

import java.util.List;
import java.util.Map;

public class JsonExpectedShiftSerializer implements ExpectedShiftSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(List<ExpectedShift> shifts) {
        return gson.toJson(Map.of("shifts", shifts.stream().map(ShiftView::of).toList()));
    }

    private record ShiftView(String date, String type, String start, String end) {
        static ShiftView of(ExpectedShift shift) {
            return new ShiftView(shift.date().toString(), shift.type().name(), shift.start().toString(), shift.end().toString());
        }
    }
}
