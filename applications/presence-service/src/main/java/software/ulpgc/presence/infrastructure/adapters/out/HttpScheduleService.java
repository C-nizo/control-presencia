package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.ShiftType;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class HttpScheduleService implements ScheduleService {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private final Gson gson = new Gson();
    private final HttpClient client;
    private final String baseUrl;

    public HttpScheduleService(HttpClient client, String baseUrl) {
        this.client = client;
        this.baseUrl = baseUrl;
    }

    @Override
    public List<ExpectedShift> findShifts(EmployeeId employee, Period period) {
        HttpResponse<String> response = send(requestFor(employee, period));
        if (response.statusCode() != 200) throw new OperationException(failureIn(response));
        return parse(response.body(), ShiftsResponse.class).shifts.stream().map(ShiftResponse::toShift).toList();
    }

    private HttpRequest requestFor(EmployeeId employee, Period period) {
        String query = "employeeId=" + URLEncoder.encode(employee.value(), StandardCharsets.UTF_8) + "&from=" + period.start() + "&to=" + period.end();
        return HttpRequest.newBuilder(URI.create(baseUrl + "/schedules/expected?" + query)).timeout(TIMEOUT).build();
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }

    private Failure failureIn(HttpResponse<String> response) {
        if (response.statusCode() / 100 != 4) return Failure.SERVICE_UNAVAILABLE;
        return switch (parse(response.body(), ErrorResponse.class).error) {
            case "INVALID_REQUEST" -> Failure.INVALID_REQUEST;
            case "EMPLOYEE_NOT_FOUND" -> Failure.EMPLOYEE_NOT_FOUND;
            case "NO_ASSIGNED_SCHEDULE" -> Failure.NO_ASSIGNED_SCHEDULE;
            case "DATE_OUT_OF_ASSIGNMENT" -> Failure.DATE_OUT_OF_ASSIGNMENT;
            default -> Failure.SERVICE_UNAVAILABLE;
        };
    }

    private <T> T parse(String body, Class<T> type) {
        try {
            return gson.fromJson(body, type);
        } catch (JsonParseException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }

    private record ErrorResponse(String error) {
    }

    private record ShiftsResponse(List<ShiftResponse> shifts) {
    }

    private record ShiftResponse(String date, String type, String start, String end) {
        ExpectedShift toShift() {
            return new ExpectedShift(LocalDate.parse(date), ShiftType.valueOf(type), Instant.parse(start), Instant.parse(end));
        }
    }
}
