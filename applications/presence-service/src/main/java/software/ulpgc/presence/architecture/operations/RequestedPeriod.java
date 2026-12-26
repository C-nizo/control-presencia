package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.in.Operation.Input;

import java.time.DateTimeException;
import java.time.LocalDate;

class RequestedPeriod {
    private static final int ISO_LENGTH = 10;

    static Period in(Input input) {
        try {
            return new Period(parse(input.require("from")), parse(input.require("to")));
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    private static LocalDate parse(String text) {
        if (text.length() != ISO_LENGTH) throw new IllegalArgumentException("Invalid date");
        return LocalDate.parse(text);
    }
}
