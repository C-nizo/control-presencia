package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.out.HolidaySerializer;

import java.util.List;
import java.util.Map;

public class JsonHolidaySerializer implements HolidaySerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Holiday holiday) {
        return gson.toJson(HolidayView.of(holiday));
    }

    @Override
    public String serialize(List<Holiday> holidays) {
        return gson.toJson(Map.of("holidays", holidays.stream().map(HolidayView::of).toList()));
    }

    private record HolidayView(String date, String name) {
        static HolidayView of(Holiday holiday) {
            return new HolidayView(holiday.date().toString(), holiday.name());
        }
    }
}
