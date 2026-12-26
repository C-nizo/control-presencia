package software.ulpgc.presence.infrastructure.adapters.in;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.javalin.http.Context;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class JavalinContextInput implements Operation.Input {
    private final Map<String, String> values = new HashMap<>();
    private final String body;

    public JavalinContextInput(Context context) {
        body = context.body();
        context.queryParamMap().forEach((name, parameters) -> values.put(name, parameters.getFirst()));
        addBody();
        values.putAll(context.pathParamMap());
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(values.get(key));
    }

    @Override
    public String body() {
        return body;
    }

    private void addBody() {
        if (body.isBlank()) return;
        try {
            JsonParser.parseString(body).getAsJsonObject().asMap().forEach(this::addField);
        } catch (JsonParseException | IllegalStateException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    private void addField(String name, JsonElement value) {
        if (value.isJsonPrimitive()) values.put(name, value.getAsString());
    }
}
