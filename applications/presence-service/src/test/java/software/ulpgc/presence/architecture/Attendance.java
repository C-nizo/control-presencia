package software.ulpgc.presence.architecture;

import software.ulpgc.presence.architecture.model.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class Attendance {
    public static Instant at(String utc) {
        return Instant.parse(utc + ":00Z");
    }

    public static ExpectedShift shift(String start, String end) {
        return new ExpectedShift(LocalDate.parse(start.substring(0, 10)), ShiftType.REGULAR, at(start), at(end));
    }

    public static Stay stay(String entry, String exit) {
        return new Stay(at(entry), Optional.of(at(exit)));
    }

    public static Stay openStay(String entry) {
        return new Stay(at(entry), Optional.empty());
    }

    public static Period period(String start, String end) {
        return new Period(LocalDate.parse(start), LocalDate.parse(end));
    }

    public static List<ExpectedShift> officeOn(String date) {
        return List.of(shift(date + "T08:00", date + "T16:00"));
    }

    public static List<ExpectedShift> shopOn(String date) {
        return List.of(shift(date + "T09:00", date + "T13:00"), shift(date + "T16:00", date + "T20:00"));
    }
}
