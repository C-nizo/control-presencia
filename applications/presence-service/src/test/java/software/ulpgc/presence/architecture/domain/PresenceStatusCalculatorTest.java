package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.model.*;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static software.ulpgc.presence.architecture.Attendance.*;
import static software.ulpgc.presence.architecture.model.PresenceStatus.*;

class PresenceStatusCalculatorTest {
    private static final ZoneId ZONE = ZoneId.of("Atlantic/Canary");
    private final WorkdayAssembler assembler = new WorkdayAssembler(ZONE);
    private final PresenceStatusCalculator calculator = new PresenceStatusCalculator(Duration.ofMinutes(5));
    private final List<ExpectedShift> office = officeOn("2027-01-04");
    private final List<ExpectedShift> shop = shopOn("2027-01-04");

    @Test
    void isOffDutyBeforeTheShiftAndDuringTheTolerance() {
        assertEquals(OFF_DUTY, statusAt("2027-01-04T07:00", office));
        assertEquals(OFF_DUTY, statusAt("2027-01-04T08:05", office));
    }

    @Test
    void isLateWhenTheShiftHasStartedWithoutAnEntry() {
        assertEquals(LATE, statusAt("2027-01-04T08:06", office));
    }

    @Test
    void isPresentAfterClockingIn() {
        assertEquals(PRESENT, statusAt("2027-01-04T07:55", office, openStay("2027-01-04T07:50")));
        assertEquals(PRESENT, statusAt("2027-01-04T10:00", office, openStay("2027-01-04T08:20")));
        assertEquals(PRESENT, statusAt("2027-01-04T10:00", List.of(), openStay("2027-01-04T09:00")));
    }

    @Test
    void isPendingWhenTheShiftEndedWithoutAnExit() {
        assertEquals(PRESENT, statusAt("2027-01-04T16:05", office, openStay("2027-01-04T08:00")));
        assertEquals(PENDING_CLOCK_OUT, statusAt("2027-01-04T16:06", office, openStay("2027-01-04T08:00")));
    }

    @Test
    void isAbsentAfterLeavingInTheMiddleOfAShift() {
        assertEquals(ABSENT, statusAt("2027-01-04T12:00", office, stay("2027-01-04T08:00", "2027-01-04T11:00")));
        assertEquals(OFF_DUTY, statusAt("2027-01-04T15:58", office, stay("2027-01-04T08:00", "2027-01-04T15:56")));
    }

    @Test
    void aMissedShiftIsAnIncidentAndNotACurrentStatus() {
        PresenceReporter reporter = new PresenceReporter(assembler, IncidentDetector.withTolerance(Duration.ofMinutes(5)));
        assertEquals(LATE, statusAt("2027-01-04T15:59", office));
        assertEquals(OFF_DUTY, statusAt("2027-01-04T16:00", office));
        assertEquals(List.of(IncidentType.ABSENCE), reporter.report(period("2027-01-04", "2027-01-04"), office, List.of(), at("2027-01-04T16:00")).incidents().stream().map(Incident::type).toList());
    }

    @Test
    void pastIncidentsDoNotChangeTheCurrentStatus() {
        List<ExpectedShift> shifts = List.of(office.getFirst(), officeOn("2027-01-05").getFirst());
        assertEquals(PRESENT, statusAt("2027-01-05T10:00", shifts, openStay("2027-01-05T08:00")));
    }

    @Test
    void isOffDutyAfterTheShiftAndDuringTheShopBreak() {
        assertEquals(OFF_DUTY, statusAt("2027-01-04T18:00", office, stay("2027-01-04T08:00", "2027-01-04T16:00")));
        assertEquals(OFF_DUTY, statusAt("2027-01-04T14:00", shop, stay("2027-01-04T09:00", "2027-01-04T13:00")));
    }

    @Test
    void isPresentDuringANightShiftAfterMidnight() {
        List<ExpectedShift> night = List.of(shift("2027-01-04T22:00", "2027-01-05T06:00"));
        assertEquals(PRESENT, statusAt("2027-01-05T03:00", night, openStay("2027-01-04T21:55")));
        assertEquals(LATE, statusAt("2027-01-05T03:00", night));
    }

    private PresenceStatus statusAt(String now, List<ExpectedShift> shifts, Stay... stays) {
        return calculator.statusIn(assembler.assemble(period("2027-01-03", "2027-01-06"), shifts, Stream.of(stays).toList(), at(now)));
    }
}
