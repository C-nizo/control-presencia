package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.ServiceException;

import javax.swing.SwingUtilities;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

class UiTask {
    private UiTask() {
    }

    static <T> void run(CompletableFuture<T> task, Consumer<T> onSuccess, Consumer<Failure> onFailure) {
        task.whenCompleteAsync((value, error) -> {
            if (error == null) onSuccess.accept(value);
            else onFailure.accept(ServiceException.failureOf(error));
        }, SwingUtilities::invokeLater);
    }
}
