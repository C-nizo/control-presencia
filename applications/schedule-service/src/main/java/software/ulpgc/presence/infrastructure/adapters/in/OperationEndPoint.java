package software.ulpgc.presence.infrastructure.adapters.in;

import io.javalin.http.Context;
import software.ulpgc.presence.architecture.ports.in.Operation;
import software.ulpgc.presence.architecture.ports.in.Operation.Output;
import software.ulpgc.presence.architecture.ports.in.Operation.Status;

public class OperationEndPoint {
    private final Operation operation;

    private OperationEndPoint(Operation operation) {
        this.operation = operation;
    }

    public static OperationEndPoint use(Operation operation) {
        return new OperationEndPoint(operation);
    }

    public void execute(Context context) {
        Output output = operation.execute(new JavalinContextInput(context));
        context.status(statusOf(output.status()))
                .contentType("application/json")
                .result(output.result());
    }

    private int statusOf(Status status) {
        return switch (status) {
            case Ok -> 200;
            case Created -> 201;
            case NoContent -> 204;
        };
    }
}
