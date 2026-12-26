package software.ulpgc.presence.infrastructure.adapters.in;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;

import java.util.Optional;

public class JsonMessageInput implements Operation.Input {
    private final JsonObject message;

    public JsonMessageInput(String text) {
        try {
            message = JsonParser.parseString(text).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(message.get(key)).filter(JsonElement::isJsonPrimitive).map(JsonElement::getAsString);
    }
}
