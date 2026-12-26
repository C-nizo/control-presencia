package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.Answer;
import software.ulpgc.presence.architecture.model.PresenceQuery;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.concurrent.CompletableFuture;
import java.util.function.ToIntFunction;

abstract class ResultSection extends JPanel {
    private static final int NOTICE_WIDTH = 240;
    private final LatestTask latest = new LatestTask();
    private final Notice notice;
    private final String title;

    ResultSection(String title, String name) {
        super(new BorderLayout(20, 14));
        this.title = title;
        this.notice = new Notice(name + "-notice", NOTICE_WIDTH);
        setOpaque(false);
    }

    abstract void show(PresenceQuery query);

    abstract void clear();

    void forget() {
        latest.discard();
        notice.clear();
        clear();
    }

    String title() {
        return title;
    }

    <T> void load(CompletableFuture<Answer<T>> task, ToIntFunction<T> onLoaded) {
        clear();
        notice.progress("Consultando…");
        latest.run(task, answer -> {
            int results = onLoaded.applyAsInt(answer.value());
            if (answer.complete()) notice.progress(textFor(results));
            else notice.warning("Falta por llegar algún fichaje. El resultado es provisional.");
        }, failure -> notice.error(FailureText.of(failure)));
    }

    private static String textFor(int results) {
        return results == 0 ? "No hay resultados." : results == 1 ? "1 resultado" : results + " resultados";
    }

    JPanel cardOf(JTable table, JComponent... controls) {
        JPanel card = Theme.card(new JPanel(new BorderLayout(0, 12)));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(Theme.line());
        scroll.getViewport().setBackground(Theme.SURFACE);
        JPanel top = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        for (JComponent control : controls) {
            top.add(control);
            top.add(Box.createHorizontalStrut(12));
        }
        top.add(notice);
        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }
}
