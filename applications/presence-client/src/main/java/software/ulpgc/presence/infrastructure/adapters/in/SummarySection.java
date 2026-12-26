package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.DayReport;
import software.ulpgc.presence.architecture.model.Hours;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.PresenceQuery;
import software.ulpgc.presence.architecture.model.PresenceReport;
import software.ulpgc.presence.architecture.ports.in.PresenceInteraction;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

import static java.util.stream.Collectors.joining;

class SummarySection extends ResultSection {
    private final Tile expected = new Tile("Horas esperadas", "expected");
    private final Tile worked = new Tile("Horas trabajadas", "worked");
    private final Tile deviation = new Tile("Desviación", "deviation");
    private final Tile pending = new Tile("Incidencias sin justificar", "pending");
    private final Tile justified = new Tile("Incidencias justificadas", "justified");
    private final DataTable<DayReport> days = new DataTable<>("days", SummarySection::cellsOf, "Día", "Esperadas", "Trabajadas", "Desviación", "Incidencias");
    private final PresenceInteraction presence;

    SummarySection(PresenceInteraction presence) {
        super("Resumen", "summary");
        this.presence = presence;
        JPanel tiles = Theme.transparent(new JPanel(new GridLayout(1, 0, 14, 0)));
        List.of(expected, worked, deviation, pending, justified).forEach(tiles::add);
        add(tiles, BorderLayout.NORTH);
        add(cardOf(days), BorderLayout.CENTER);
    }

    @Override
    void show(PresenceQuery query) {
        load(presence.findReport(query), this::showReport);
    }

    @Override
    void clear() {
        List.of(expected, worked, deviation, pending, justified).forEach(Tile::clear);
        days.showItems(List.of());
    }

    private int showReport(PresenceReport report) {
        Hours hours = report.hours();
        expected.show(PresenceText.textOf(hours.expected()), Theme.TEXT);
        worked.show(PresenceText.textOf(hours.worked()), Theme.TEXT);
        deviation.show(PresenceText.signed(hours.deviation()), hours.deviation().isNegative() ? Theme.ERROR : Theme.TEXT);
        pending.show(String.valueOf(report.pendingIncidents()), report.pendingIncidents() > 0 ? Theme.ERROR : Theme.TEXT);
        justified.show(String.valueOf(report.justifiedIncidents()), report.justifiedIncidents() > 0 ? Theme.SUCCESS : Theme.TEXT);
        return days.showItems(report.days());
    }

    private static List<String> cellsOf(DayReport day) {
        return List.of(
                DateField.textOf(day.date()) + (day.finished() ? "" : " (en curso)"),
                PresenceText.textOf(day.hours().expected()),
                PresenceText.textOf(day.hours().worked()),
                PresenceText.signed(day.hours().deviation()),
                day.incidents().stream().map(SummarySection::textOf).collect(joining(", "))
        );
    }

    private static String textOf(Incident incident) {
        return PresenceText.nameOf(incident.type()) + " (" + PresenceText.situationOf(incident).toLowerCase() + ")";
    }
}
