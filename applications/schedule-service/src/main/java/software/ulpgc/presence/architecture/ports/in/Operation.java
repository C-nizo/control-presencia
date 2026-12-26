package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;

import java.util.Optional;

public interface Operation {
    Output execute(Input input);

    interface Input {
        Optional<String> get(String key);
        String body();

        default String require(String key) {
            return get(key).orElseThrow(() -> new OperationException(Failure.INVALID_REQUEST));
        }
    }

    record Output(Status status, String result) {
        public static Output ok(String result) {
            return new Output(Status.Ok, result);
        }

        public static Output noContent() {
            return new Output(Status.NoContent, "");
        }

        public static Output created(String result) {
            return new Output(Status.Created, result);
        }
    }

    enum Status {
        Ok, Created, NoContent
    }
}
