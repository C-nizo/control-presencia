package software.ulpgc.presence.infrastructure.adapters.in;

import io.javalin.http.Context;
import software.ulpgc.presence.architecture.ports.in.Operation;

import java.util.Optional;

public class JavalinContextInput implements Operation.Input {
    private final Context context;

    public JavalinContextInput(Context context) {
        this.context = context;
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(context.pathParamMap().get(key)).or(() -> Optional.ofNullable(context.queryParam(key)));
    }
}
