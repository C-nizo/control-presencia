package software.ulpgc.presence.architecture;

import java.util.concurrent.CompletionException;

public class ServiceException extends RuntimeException {
    private final Failure failure;

    public ServiceException(Failure failure) {
        super(failure.name());
        this.failure = failure;
    }

    public static Failure failureOf(Throwable error) {
        if (error instanceof CompletionException && error.getCause() != null) return failureOf(error.getCause());
        return error instanceof ServiceException exception ? exception.failure : Failure.UNEXPECTED;
    }
}
