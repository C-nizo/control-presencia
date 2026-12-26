package software.ulpgc.presence.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.PresenceSerializer;

import java.util.List;
import java.util.Optional;

public class JsonPresenceSerializer implements PresenceSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(PresenceStatus status, boolean complete) {
        return gson.toJson(new StatusView(complete, status.name()));
    }

    @Override
    public String serialize(PresenceReport report, Justifications justifications, boolean complete) {
        return gson.toJson(new SummaryView(
                complete,
                report.expected().toString(),
                report.worked().toString(),
                report.deviation().toString(),
                report.days().stream().map(day -> DayView.of(day, justifications)).toList()
        ));
    }

    @Override
    public String serializeIncidents(List<Incident> incidents, Justifications justifications, boolean complete) {
        return gson.toJson(new IncidentsView(complete, viewsOf(incidents, justifications)));
    }

    @Override
    public String serialize(Justification justification) {
        return gson.toJson(IncidentView.of(justification.incident(), Optional.of(justification)));
    }

    @Override
    public String serializeEvents(List<TrackingEvent> events, boolean complete) {
        return gson.toJson(new EventsView(complete, events.stream().map(EventView::of).toList()));
    }

    private static List<IncidentView> viewsOf(List<Incident> incidents, Justifications justifications) {
        return incidents.stream().map(incident -> IncidentView.of(incident, justifications.of(incident))).toList();
    }

    private record StatusView(boolean complete, String status) {
    }

    private record SummaryView(boolean complete, String expected, String worked, String deviation, List<DayView> days) {
    }

    private record IncidentsView(boolean complete, List<IncidentView> incidents) {
    }

    private record EventsView(boolean complete, List<EventView> events) {
    }

    private record DayView(String date, boolean finished, String expected, String worked, String deviation, List<IncidentView> incidents) {
        static DayView of(WorkdayReport report, Justifications justifications) {
            Workday workday = report.workday();
            return new DayView(
                    workday.date().toString(),
                    workday.isFinished(),
                    workday.expected().toString(),
                    workday.worked().toString(),
                    workday.deviation().toString(),
                    viewsOf(report.incidents(), justifications)
            );
        }
    }

    private record IncidentView(String type, String date, String start, String duration, boolean justified, JustificationView justification) {
        static IncidentView of(Incident incident, Optional<Justification> justification) {
            return new IncidentView(
                    incident.type().name(),
                    incident.date().toString(),
                    incident.start().toString(),
                    incident.duration().toString(),
                    justification.isPresent(),
                    justification.map(JustificationView::of).orElse(null)
            );
        }
    }

    private record JustificationView(String reason, String ts) {
        static JustificationView of(Justification justification) {
            return new JustificationView(justification.reason(), justification.ts().toString());
        }
    }

    private record EventView(String id, String employeeId, String buildingId, int sequence, String ts, String type, String origin) {
        static EventView of(TrackingEvent event) {
            return new EventView(
                    event.id().value(),
                    event.employee().value(),
                    event.building().value(),
                    event.sequence(),
                    event.ts().toString(),
                    event.type().name(),
                    event.origin().name()
            );
        }
    }
}
