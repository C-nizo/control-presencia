package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public class PresenceEvaluator {
    private final ScheduleService schedules;
    private final WorkdayAssembler assembler;
    private final PresenceReporter reporter;
    private final PresenceStatusCalculator calculator;
    private final ZoneId zone;
    private final Clock clock;

    public PresenceEvaluator(ScheduleService schedules, ZoneId zone, Duration tolerance, Clock clock) {
        this.schedules = schedules;
        this.assembler = new WorkdayAssembler(zone);
        this.reporter = new PresenceReporter(assembler, IncidentDetector.withTolerance(tolerance));
        this.calculator = new PresenceStatusCalculator(tolerance);
        this.zone = zone;
        this.clock = clock;
    }

    public PresenceReport report(EventHistory history, Period period) {
        List<ExpectedShift> shifts = schedules.findShifts(history.employee(), period.extended());
        return reporter.report(period, shifts, history.stays(), clock.instant());
    }

    public PresenceStatus statusOf(EventHistory history) {
        Instant now = clock.instant();
        Period period = Period.around(referenceDateOf(history, now));
        List<ExpectedShift> shifts = schedules.findShifts(history.employee(), period.extended());
        return calculator.statusIn(assembler.assemble(period, shifts, history.stays(), now));
    }

    public List<TrackingEvent> eventsIn(EventHistory history, Period period) {
        return history.events().stream().filter(event -> period.contains(dateOf(event.ts()))).toList();
    }

    private LocalDate referenceDateOf(EventHistory history, Instant now) {
        return dateOf(history.stays().stream().filter(Stay::isOpen).findFirst().map(Stay::entry).orElse(now));
    }

    private LocalDate dateOf(Instant instant) {
        return LocalDate.ofInstant(instant, zone);
    }
}
