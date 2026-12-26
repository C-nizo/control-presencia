package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

class Submission {
    private final Notice notice;
    private final Runnable onSettled;
    private final List<FlatButton> buttons;

    Submission(Notice notice, Runnable onSettled, FlatButton... buttons) {
        this.notice = notice;
        this.onSettled = onSettled;
        this.buttons = List.of(buttons);
    }

    void run(Supplier<CompletableFuture<Void>> action, String success, Runnable onSuccess) {
        try {
            start(action.get(), success, onSuccess);
        } catch (InvalidInputException e) {
            notice.error(e.getMessage());
        }
    }

    private void start(CompletableFuture<Void> task, String success, Runnable onSuccess) {
        setEnabled(false);
        notice.progress("Guardando…");
        UiTask.run(task, done -> {
            settle();
            notice.success(success);
            onSuccess.run();
        }, failure -> {
            settle();
            explain(failure);
        });
    }

    private void settle() {
        setEnabled(true);
        onSettled.run();
    }

    private void explain(Failure failure) {
        if (failure.leavesDoubt()) notice.warning("No ha llegado la confirmación y no se sabe si se ha guardado. Comprueba la lista antes de repetirlo.");
        else notice.error(FailureText.of(failure));
    }

    private void setEnabled(boolean enabled) {
        buttons.forEach(button -> button.setEnabled(enabled));
    }
}
