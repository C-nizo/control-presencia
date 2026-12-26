package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;

import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

class Listing<T> extends JPanel {
    private static final int WIDTH = 420;
    private final DataTable<T> table;
    private final Notice notice;
    private final String empty;
    private final LatestTask latest = new LatestTask();

    Listing(String name, String empty, Function<T, List<String>> cells, String... columns) {
        super(new BorderLayout(0, 12));
        this.table = new DataTable<>(name, cells, columns);
        this.notice = new Notice(name + "-notice", WIDTH);
        this.empty = empty;
        Theme.card(this);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(Theme.line());
        scroll.getViewport().setBackground(Theme.SURFACE);
        add(notice, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    Listing<T> withActions(FlatButton... buttons) {
        JPanel row = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        for (FlatButton button : buttons) {
            row.add(button);
            row.add(Box.createHorizontalStrut(10));
        }
        add(row, BorderLayout.SOUTH);
        return this;
    }

    void load(CompletableFuture<List<T>> task) {
        notice.progress("Cargando…");
        latest.run(task, this::showItems, this::failed);
    }

    void showItems(List<T> items) {
        table.showItems(items);
        notice.progress(items.isEmpty() ? empty : items.size() == 1 ? "1 resultado" : items.size() + " resultados");
    }

    void showNothing(String text) {
        table.showItems(List.of());
        notice.progress(text);
    }

    T selected() {
        return table.selected().orElseThrow(() -> new InvalidInputException("Selecciona primero una fila de la lista."));
    }

    private void failed(Failure failure) {
        table.showItems(List.of());
        notice.error("No se ha podido cargar la lista. " + FailureText.of(failure));
    }
}
