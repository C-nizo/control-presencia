package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

public record PresenceReport(List<WorkdayReport> days) {
    public PresenceReport {
        days = List.copyOf(days);
    }

    public Duration expected() {
        return totalOf(Workday::expected);
    }

    public Duration worked() {
        return totalOf(Workday::worked);
    }

    public Duration deviation() {
        return totalOf(Workday::deviation);
    }

    public List<Incident> incidents() {
        return days.stream().flatMap(day -> day.incidents().stream()).toList();
    }

    private Duration totalOf(Function<Workday, Duration> measure) {
        return days.stream()
                .map(WorkdayReport::workday)
                .filter(Workday::isFinished)
                .map(measure)
                .reduce(Duration.ZERO, Duration::plus);
    }
}
