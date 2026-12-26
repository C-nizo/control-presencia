package software.ulpgc.presence.architecture.domain;

import software.ulpgc.presence.architecture.model.ExpectedShift;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.PresenceReport;
import software.ulpgc.presence.architecture.model.Stay;
import software.ulpgc.presence.architecture.model.WorkdayReport;

import java.time.Instant;
import java.util.List;

public class PresenceReporter {
    private final WorkdayAssembler assembler;
    private final IncidentDetector detector;

    public PresenceReporter(WorkdayAssembler assembler, IncidentDetector detector) {
        this.assembler = assembler;
        this.detector = detector;
    }

    public PresenceReport report(Period period, List<ExpectedShift> shifts, List<Stay> stays, Instant now) {
        return new PresenceReport(assembler.assemble(period, shifts, stays, now).stream()
                .map(workday -> new WorkdayReport(workday, detector.incidentsIn(workday)))
                .toList());
    }
}
