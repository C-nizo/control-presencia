package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

class LatestTask {
    private CompletableFuture<?> latest = new CompletableFuture<>();

    void discard() {
        latest = new CompletableFuture<>();
    }

    <T> void run(CompletableFuture<T> task, Consumer<T> onSuccess, Consumer<Failure> onFailure) {
        latest = task;
        UiTask.run(task, value -> {
            if (task == latest) onSuccess.accept(value);
        }, failure -> {
            if (task == latest) onFailure.accept(failure);
        });
    }
}
