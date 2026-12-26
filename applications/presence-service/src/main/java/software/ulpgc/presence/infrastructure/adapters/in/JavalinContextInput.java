package software.ulpgc.presence.infrastructure.adapters.in;

import io.javalin.http.Context;
import software.ulpgc.presence.architecture.ports.in.Operation;

import java.util.Optional;

public class JavalinContextInput implements Operation.Input {
    private final Context context;
    private final Operation.Input body;

    public JavalinContextInput(Context context) {
        this.context = context;
        this.body = context.body().isBlank() ? key -> Optional.empty() : new JsonMessageInput(context.body());
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(context.pathParamMap().get(key))
                .or(() -> Optional.ofNullable(context.queryParam(key)))
                .or(() -> body.get(key));
    }
}
