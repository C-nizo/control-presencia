package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.out.HolidayService;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HttpHolidayService implements HolidayService {
    private static final String HOLIDAYS = "/schedules/holidays";
    private final JsonHttpClient client;

    public HttpHolidayService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<List<Holiday>> findAll() {
        return client.send("GET", HOLIDAYS, HolidaysResponse.class).thenApply(HolidaysResponse::toHolidays);
    }

    @Override
    public CompletableFuture<Void> add(Holiday holiday) {
        HolidayView view = new HolidayView(holiday.date().toString(), holiday.name());
        return client.send("POST", HOLIDAYS, view, HolidayView.class).thenAccept(saved -> {});
    }

    @Override
    public CompletableFuture<Void> remove(Holiday holiday) {
        return client.send("DELETE", HOLIDAYS + "/" + holiday.date(), Void.class);
    }

    private record HolidaysResponse(List<HolidayView> holidays) {
        List<Holiday> toHolidays() {
            return holidays.stream().map(view -> new Holiday(LocalDate.parse(view.date()), view.name())).toList();
        }
    }

    private record HolidayView(String date, String name) {
    }
}
