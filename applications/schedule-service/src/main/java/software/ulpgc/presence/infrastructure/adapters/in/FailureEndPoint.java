package software.ulpgc.presence.infrastructure.adapters.in;

import com.google.gson.Gson;
import io.javalin.http.Context;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;

import java.util.Map;

public class FailureEndPoint {
    private static final System.Logger LOGGER = System.getLogger(FailureEndPoint.class.getName());
    private final Gson gson = new Gson();

    public void handle(OperationException exception, Context context) {
        respond(context, statusOf(exception.failure()), exception.failure().name());
    }

    public void handleUnexpected(Exception exception, Context context) {
        LOGGER.log(System.Logger.Level.ERROR, "Unexpected failure", exception);
        respond(context, 500, "INTERNAL_ERROR");
    }

    private void respond(Context context, int status, String error) {
        context.status(status)
                .contentType("application/json")
                .result(gson.toJson(Map.of("error", error)));
    }

    private int statusOf(Failure failure) {
        return switch (failure) {
            case INVALID_REQUEST -> 400;
            case EMPLOYEE_NOT_FOUND, SCHEDULE_NOT_FOUND, ASSIGNMENT_NOT_FOUND, HOLIDAY_NOT_FOUND -> 404;
            case EMPLOYEE_INACTIVE, ASSIGNMENT_OVERLAP, ASSIGNMENT_CONFLICT, SHIFT_OVERLAP, NO_ASSIGNED_SCHEDULE,
                 DATE_OUT_OF_ASSIGNMENT, HOLIDAY_ALREADY_EXISTS -> 409;
            case SERVICE_UNAVAILABLE -> 503;
        };
    }
}
