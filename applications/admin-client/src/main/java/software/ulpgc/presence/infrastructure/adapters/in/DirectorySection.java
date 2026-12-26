package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.DirectoryEntry;
import software.ulpgc.presence.architecture.ports.in.DirectoryInteraction;

import javax.swing.JTextField;
import java.util.List;
import java.util.concurrent.CompletableFuture;

class DirectorySection extends Section {
    private final JTextField id = Theme.field(new JTextField(), "id");
    private final JTextField name = Theme.field(new JTextField(), "name");
    private final FlatButton add = FlatButton.primary("Dar de alta", "add");
    private final FlatButton deactivate = FlatButton.secondary("Dar de baja", "deactivate");
    private final Notice notice = new Notice("form-notice", Form.WIDTH);
    private final Submission submission = new Submission(notice, this::refresh, add, deactivate);
    private final Listing<DirectoryEntry> listing;
    private final DirectoryInteraction directory;
    private final Confirmation confirmation;
    private final DirectoryTexts texts;

    DirectorySection(DirectoryTexts texts, DirectoryInteraction directory, Confirmation confirmation) {
        super(texts.title());
        this.texts = texts;
        this.directory = directory;
        this.confirmation = confirmation;
        this.listing = new Listing<>("entries", texts.empty(), this::cellsOf, "Identificador", "Nombre", "Situación");
        arrange(texts.description(), listing.withActions(deactivate), new Form(texts.form())
                .field("Identificador", id).hint(texts.idHint())
                .field("Nombre", name)
                .actions(add)
                .item(notice));
        add.addActionListener(event -> add());
        name.addActionListener(event -> add.doClick());
        deactivate.addActionListener(event -> submission.run(this::deactivation, "Baja registrada.", () -> {}));
    }

    @Override
    void refresh() {
        listing.load(directory.findAll());
    }

    private void add() {
        submission.run(() -> directory.add(id.getText(), name.getText()), "Alta registrada.", () -> {
            id.setText("");
            name.setText("");
            id.requestFocusInWindow();
        });
    }

    private CompletableFuture<Void> deactivation() {
        DirectoryEntry entry = listing.selected();
        if (!entry.active()) throw new InvalidInputException(entry.id() + " ya está de baja.");
        if (!confirmation.confirm("¿Dar de baja a " + entry.id() + "? " + texts.deactivation())) throw new InvalidInputException("No se ha cambiado nada.");
        return directory.deactivate(entry);
    }

    private List<String> cellsOf(DirectoryEntry entry) {
        return List.of(entry.id(), entry.name(), entry.active() ? "Activo" : "De baja");
    }
}
