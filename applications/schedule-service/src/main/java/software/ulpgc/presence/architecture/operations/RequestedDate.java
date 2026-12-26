package software.ulpgc.presence.architecture.operations;

import software.ulpgc.presence.architecture.Failure;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.ports.in.Operation.Input;

import java.time.DateTimeException;
import java.time.LocalDate;

class RequestedDate {
    private static final int ISO_LENGTH = 10;

    static LocalDate in(Input input, String key) {
        return parse(input.require(key));
    }

    static Period closedPeriodIn(Input input) {
        return periodBetween(in(input, "from"), in(input, "to"));
    }

    static Period periodIn(Input input) {
        LocalDate from = in(input, "from");
        return input.get("to").map(to -> periodBetween(from, parse(to))).orElseGet(() -> Period.startingOn(from));
    }

    private static Period periodBetween(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) throw new OperationException(Failure.INVALID_REQUEST);
        return new Period(from, to);
    }

    private static LocalDate parse(String text) {
        if (text.length() != ISO_LENGTH) throw new OperationException(Failure.INVALID_REQUEST);
        try {
            return LocalDate.parse(text);
        } catch (DateTimeException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
