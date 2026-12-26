package software.ulpgc.presence.architecture.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.ulpgc.presence.architecture.model.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static software.ulpgc.presence.architecture.Attendance.*;
import static software.ulpgc.presence.architecture.model.IncidentType.*;

class PresenceReporterTest {
    private static final Period MONDAY = period("2027-01-04", "2027-01-04");
    private static final String NEXT_DAY = "2027-01-05T12:00";
    private final PresenceReporter reporter = new PresenceReporter(new WorkdayAssembler(ZoneId.of("Atlantic/Canary")), IncidentDetector.withTolerance(Duration.ofMinutes(5)));

    @Test
    void lateOfficeDay() {
        PresenceReport report = report(officeOn("2027-01-04"), stay("2027-01-04T08:20", "2027-01-04T16:00"));
        assertTimes(report, "PT8H", "PT7H40M", "PT-20M");
        assertEquals(List.of(incident(LATE_ARRIVAL, "2027-01-04T08:00", "PT20M")), report.incidents());
    }

    @Test
    void shopDayWithEarlyDeparture() {
        PresenceReport report = report(shopOn("2027-01-04"), stay("2027-01-04T09:00", "2027-01-04T13:00"), stay("2027-01-04T16:00", "2027-01-04T19:30"));
        assertTimes(report, "PT8H", "PT7H30M", "PT-30M");
        assertEquals(List.of(incident(EARLY_DEPARTURE, "2027-01-04T19:30", "PT30M")), report.incidents());
    }

    @Test
    void hospitalNightBelongsToTheDayItStarts() {
        PresenceReport report = report(List.of(shift("2027-01-04T22:00", "2027-01-05T06:00")), stay("2027-01-04T21:55", "2027-01-05T06:05"));
        assertTimes(report, "PT8H", "PT8H10M", "PT10M");
        assertEquals(LocalDate.of(2027, 1, 4), report.days().getFirst().workday().date());
        assertEquals(List.of(), report.incidents());
    }

    @Test
    void lateNightArrivalAfterMidnightStillBelongsToTheShift() {
        PresenceReport report = report(List.of(shift("2027-01-04T22:00", "2027-01-05T06:00")), stay("2027-01-05T00:30", "2027-01-05T06:00"));
        assertTimes(report, "PT8H", "PT5H30M", "PT-2H-30M");
        assertEquals(List.of(incident(LATE_ARRIVAL, "2027-01-04T22:00", "PT2H30M")), report.incidents());
    }

    @Test
    void completeGuard() {
        PresenceReport report = report(List.of(shift("2027-01-04T08:00", "2027-01-05T08:00")), stay("2027-01-04T08:00", "2027-01-05T08:00"));
        assertTimes(report, "PT24H", "PT24H", "PT0S");
        assertEquals(List.of(), report.incidents());
    }

    @ParameterizedTest
    @CsvSource({"08:05,15:55,0", "08:06,15:55,1", "08:05,15:54,1", "08:06,15:54,2"})
    void toleranceIncludesItsLimit(String entry, String exit, int incidents) {
        assertEquals(incidents, report(officeOn("2027-01-04"), stay("2027-01-04T" + entry, "2027-01-04T" + exit)).incidents().size());
    }

    @Test
    void toleranceDoesNotChangeTheTimeWorked() {
        assertEquals(Duration.ofMinutes(-10), report(officeOn("2027-01-04"), stay("2027-01-04T08:05", "2027-01-04T15:55")).deviation());
    }

    @Test
    void absentOfficeDay() {
        PresenceReport report = report(officeOn("2027-01-04"));
        assertTimes(report, "PT8H", "PT0S", "PT-8H");
        assertEquals(List.of(incident(ABSENCE, "2027-01-04T08:00", "PT8H")), report.incidents());
    }

    @Test
    void absenceOfOneOfTheShopShifts() {
        PresenceReport report = report(shopOn("2027-01-04"), stay("2027-01-04T09:00", "2027-01-04T13:00"));
        assertEquals(List.of(incident(ABSENCE, "2027-01-04T16:00", "PT4H")), report.incidents());
    }

    @Test
    void forgottenClockOutAddsNoHoursAndDoesNotHideTheNextAbsence() {
        List<ExpectedShift> shifts = List.of(officeOn("2027-01-04").getFirst(), officeOn("2027-01-05").getFirst());
        PresenceReport report = reporter.report(period("2027-01-04", "2027-01-05"), shifts, List.of(openStay("2027-01-04T08:20")), at("2027-01-05T18:00"));
        assertTimes(report, "PT16H", "PT0S", "PT-16H");
        assertEquals(List.of(LATE_ARRIVAL, MISSING_CLOCK_OUT, ABSENCE), typesOf(report));
    }

    @Test
    void clockOutIsNotMissingUntilTheToleranceEnds() {
        List<Stay> stays = List.of(openStay("2027-01-04T08:00"));
        assertEquals(List.of(), reporter.report(MONDAY, officeOn("2027-01-04"), stays, at("2027-01-04T16:05")).incidents());
        assertEquals(List.of(MISSING_CLOCK_OUT), typesOf(reporter.report(MONDAY, officeOn("2027-01-04"), stays, at("2027-01-04T16:06"))));
    }

    @Test
    void workWithoutAShiftIsUnplannedButCounts() {
        PresenceReport report = report(List.of(), stay("2027-01-04T10:00", "2027-01-04T12:00"));
        assertTimes(report, "PT0S", "PT2H", "PT2H");
        assertEquals(List.of(incident(UNPLANNED_WORK, "2027-01-04T10:00", "PT2H")), report.incidents());
    }

    @Test
    void breakInsideAShiftReducesHoursWithoutAnIncident() {
        PresenceReport report = report(officeOn("2027-01-04"), stay("2027-01-04T08:00", "2027-01-04T11:00"), stay("2027-01-04T12:00", "2027-01-04T16:00"));
        assertTimes(report, "PT8H", "PT7H", "PT-1H");
        assertEquals(List.of(), report.incidents());
    }

    @Test
    void stayCountsInTheWorkdayItOverlapsMost() {
        List<ExpectedShift> shifts = List.of(shift("2027-01-04T22:00", "2027-01-05T06:00"), shift("2027-01-05T08:00", "2027-01-05T16:00"));
        PresenceReport report = reporter.report(period("2027-01-04", "2027-01-05"), shifts, List.of(stay("2027-01-05T05:00", "2027-01-05T16:00")), at("2027-01-05T18:00"));
        assertEquals(Duration.ZERO, report.days().getFirst().workday().worked());
        assertEquals(Duration.ofHours(11), report.days().getLast().workday().worked());
    }

    @Test
    void totalsLeaveOutUnfinishedDaysAndFutureShiftsHaveNoIncidents() {
        List<ExpectedShift> shifts = List.of(officeOn("2027-01-04").getFirst(), officeOn("2027-01-05").getFirst());
        PresenceReport report = reporter.report(period("2027-01-04", "2027-01-05"), shifts, List.of(stay("2027-01-04T08:00", "2027-01-04T16:00")), at("2027-01-05T07:00"));
        assertEquals(2, report.days().size());
        assertTimes(report, "PT8H", "PT8H", "PT0S");
        assertEquals(List.of(), report.incidents());
    }

    @Test
    void leavesOutDaysOutsideThePeriod() {
        List<ExpectedShift> shifts = List.of(shift("2027-01-03T22:00", "2027-01-04T06:00"));
        assertEquals(List.of(), report(shifts, stay("2027-01-04T00:10", "2027-01-04T06:00")).days());
    }

    private PresenceReport report(List<ExpectedShift> shifts, Stay... stays) {
        return reporter.report(MONDAY, shifts, List.of(stays), at(NEXT_DAY));
    }

    private Incident incident(IncidentType type, String start, String duration) {
        return new Incident(type, LocalDate.of(2027, 1, 4), at(start), Duration.parse(duration));
    }

    private List<IncidentType> typesOf(PresenceReport report) {
        return report.incidents().stream().map(Incident::type).toList();
    }

    private void assertTimes(PresenceReport report, String expected, String worked, String deviation) {
        assertEquals(List.of(Duration.parse(expected), Duration.parse(worked), Duration.parse(deviation)), List.of(report.expected(), report.worked(), report.deviation()));
    }
}
