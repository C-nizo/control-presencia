package software.ulpgc.presence.architecture;

public class OperationException extends RuntimeException {
    private final Failure failure;

    public OperationException(Failure failure) {
        super(failure.name());
        this.failure = failure;
    }

    public Failure failure() {
        return failure;
    }
}
