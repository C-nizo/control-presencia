package software.ulpgc.presence.infrastructure.adapters.in;

class InvalidInputException extends RuntimeException {
    InvalidInputException(String message) {
        super(message);
    }
}
