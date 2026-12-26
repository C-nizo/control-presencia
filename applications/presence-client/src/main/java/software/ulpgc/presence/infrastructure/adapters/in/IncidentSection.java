package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentFilter;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.model.PresenceQuery;
import software.ulpgc.presence.architecture.ports.in.PresenceInteraction;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

class IncidentSection extends ResultSection {
    private static final int SCROLL_STEP = 16;
    private static final String CHOOSE = "Selecciona una incidencia de la lista.";
    private final Selector<Optional<Incident.Type>> type = new Selector<>("type", value -> value.map(PresenceText::nameOf).orElse("Todos los tipos"));
    private final Selector<Optional<Boolean>> situation = new Selector<>("situation",
            value -> value.map(justified -> justified ? "Justificadas" : "Sin justificar").orElse("Todas las situaciones"));
    private final WrappingText chosen = new WrappingText("chosen", Form.WIDTH, Font.PLAIN, 14, Theme.TEXT);
    private final ReasonArea reason = new ReasonArea("reason");
    private final FlatButton justify = FlatButton.primary("Justificar", "justify");
    private final Notice justifyNotice = new Notice("justify-notice", Form.WIDTH);
    private final Submission submission = new Submission(justifyNotice, this::reload, justify);
    private final DataTable<Incident> incidents = new DataTable<>("incidents", this::cellsOf, "Día", "Incidencia", "Hora", "Duración", "Situación", "Motivo")
            .highlighting(Map.of(PresenceText.PENDING, Theme.ERROR, PresenceText.JUSTIFIED, Theme.SUCCESS));
    private final PresenceInteraction presence;
    private final PresenceText texts;
    private Optional<PresenceQuery> current = Optional.empty();

    IncidentSection(PresenceInteraction presence, PresenceText texts) {
        super("Incidencias", "incident");
        this.presence = presence;
        this.texts = texts;
        type.showChoices(Stream.concat(Stream.of(Optional.<Incident.Type>empty()), Stream.of(Incident.Type.values()).map(Optional::of)).toList());
        situation.showChoices(List.of(Optional.empty(), Optional.of(false), Optional.of(true)));
        type.setSelectedIndex(0);
        situation.setSelectedIndex(0);
        add(cardOf(incidents, type, situation), BorderLayout.CENTER);
        add(side(), BorderLayout.EAST);
        type.addActionListener(event -> reload());
        situation.addActionListener(event -> reload());
        incidents.getSelectionModel().addListSelectionListener(event -> showChosen());
        justify.addActionListener(event -> submission.run(this::justification, "Incidencia justificada.", () -> reason.setText("")));
        showChosen();
    }

    @Override
    void show(PresenceQuery query) {
        if (!current.equals(Optional.of(query))) justifyNotice.clear();
        current = Optional.of(query);
        reload();
    }

    @Override
    void forget() {
        super.forget();
        current = Optional.empty();
    }

    @Override
    void clear() {
        incidents.showItems(List.of());
    }

    private JScrollPane side() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.add(new Form("Justificar")
                .item(chosen)
                .field("Motivo (hasta 200 caracteres)", reason)
                .hint("No cambia los fichajes ni las horas. El motivo no se puede modificar después.")
                .actions(justify)
                .item(justifyNotice), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(SCROLL_STEP);
        return scroll;
    }

    private void reload() {
        IncidentFilter filter = new IncidentFilter(type.selected().orElseThrow(), situation.selected().orElseThrow());
        current.ifPresent(query -> load(presence.findIncidents(query, filter), incidents::showItems));
    }

    private CompletableFuture<Void> justification() {
        Incident incident = incidents.selected().orElseThrow(() -> new InvalidInputException(CHOOSE));
        if (reason.getText().isBlank()) throw new InvalidInputException("Escribe el motivo.");
        return presence.justify(current.orElseThrow().employee(), incident, reason.getText());
    }

    private void showChosen() {
        chosen.setText(incidents.selected().map(this::describe).orElse(CHOOSE));
    }

    private String describe(Incident incident) {
        String text = PresenceText.nameOf(incident.type()) + " del " + DateField.textOf(incident.date()) + ".";
        return text + incident.justification().map(this::describe).orElse("");
    }

    private String describe(Justification justification) {
        return " Justificada el " + texts.momentOf(justification.ts()) + ": " + justification.reason();
    }

    private List<String> cellsOf(Incident incident) {
        return List.of(
                DateField.textOf(incident.date()),
                PresenceText.nameOf(incident.type()),
                texts.timeOf(incident.start()),
                incident.duration().isZero() ? "" : PresenceText.textOf(incident.duration()),
                PresenceText.situationOf(incident),
                incident.justification().map(Justification::reason).orElse("")
        );
    }
}
