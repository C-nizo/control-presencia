package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.PresenceQuery;
import software.ulpgc.presence.architecture.ports.in.PresenceInteraction;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

public class PresenceView extends JPanel {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = Theme.transparent(new JPanel(cards));
    private final JPanel menu = new JPanel();
    private final ButtonGroup options = new ButtonGroup();
    private Optional<PresenceQuery> current = Optional.empty();
    private ResultSection visible;

    public PresenceView(PresenceInteraction presence, Clock clock) {
        super(new BorderLayout());
        PresenceText texts = new PresenceText(clock.getZone());
        QueryBar queries = new QueryBar(presence, clock, this::show);
        setPreferredSize(new Dimension(1280, 760));
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Theme.ACCENT);
        menu.setBorder(BorderFactory.createEmptyBorder(24, 14, 24, 14));
        menu.add(Theme.label("Presencia", Font.BOLD, 18, Color.WHITE));
        menu.add(Box.createVerticalStrut(20));
        List.of(new SummarySection(presence), new IncidentSection(presence, texts), new EventSection(presence, texts)).forEach(this::addSection);
        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setBackground(Theme.BACKGROUND);
        main.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
        main.add(queries, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        add(menu, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
        options.getElements().nextElement().doClick(0);
        queries.loadEmployees();
    }

    private void addSection(ResultSection section) {
        MenuButton option = new MenuButton(section.title());
        option.addActionListener(event -> open(section));
        options.add(option);
        menu.add(option);
        menu.add(Box.createVerticalStrut(4));
        content.add(section, section.title());
    }

    private void open(ResultSection section) {
        visible = section;
        showCurrent();
        cards.show(content, section.title());
    }

    private void show(Optional<PresenceQuery> query) {
        current = query;
        showCurrent();
    }

    private void showCurrent() {
        current.ifPresentOrElse(visible::show, visible::forget);
    }
}
