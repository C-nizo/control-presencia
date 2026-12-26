package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.EmployeeService;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public class HttpEmployeeService implements EmployeeService {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);
    private final Gson gson = new Gson();
    private final HttpClient client;
    private final String baseUrl;

    public HttpEmployeeService(HttpClient client, String baseUrl) {
        this.client = client;
        this.baseUrl = baseUrl;
    }

    @Override
    public Optional<Employee> find(EmployeeId id) {
        HttpResponse<String> response = send(requestFor(id));
        if (response.statusCode() / 100 == 4) return Optional.empty();
        if (response.statusCode() != 200) throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        return parse(response.body()).filter(employee -> id.value().equals(employee.id)).map(employee -> employeeWith(id, employee));
    }

    private HttpRequest requestFor(EmployeeId id) {
        return HttpRequest.newBuilder(URI.create(baseUrl + "/employees/" + URLEncoder.encode(id.value(), StandardCharsets.UTF_8)))
                .timeout(TIMEOUT)
                .build();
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

    private Optional<EmployeeResponse> parse(String body) {
        try {
            return Optional.ofNullable(gson.fromJson(body, EmployeeResponse.class));
        } catch (JsonParseException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }

    private Employee employeeWith(EmployeeId id, EmployeeResponse response) {
        return new Employee(id, Optional.ofNullable(response.deactivatedAt).map(Instant::parse));
    }

    private record EmployeeResponse(String id, String deactivatedAt) {
    }
}
