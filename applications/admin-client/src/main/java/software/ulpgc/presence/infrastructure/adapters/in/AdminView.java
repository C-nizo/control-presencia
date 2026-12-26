package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.ports.in.AdminInteractions;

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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public class AdminView extends JPanel {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel menu = new JPanel();
    private final ButtonGroup options = new ButtonGroup();

    public AdminView(AdminInteractions interactions, Confirmation confirmation, ZoneId zone) {
        super(new BorderLayout());
        LocalDate today = LocalDate.now(zone);
        List<Section> sections = List.of(
                new DirectorySection(DirectoryTexts.employees(), interactions.employees(), confirmation),
                new DirectorySection(DirectoryTexts.buildings(), interactions.buildings(), confirmation),
                new ScheduleSection(interactions.schedules(), today),
                new AssignmentSection(interactions.assignments(), interactions.employees(), interactions.schedules(), today),
                new HolidaySection(interactions.holidays()),
                new ManualClockingSection(interactions.clockings(), interactions.employees(), interactions.buildings(), zone)
        );
        setPreferredSize(new Dimension(1280, 760));
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Theme.ACCENT);
        menu.setBorder(BorderFactory.createEmptyBorder(24, 14, 24, 14));
        menu.add(Theme.label("Administración", Font.BOLD, 18, Color.WHITE));
        menu.add(Box.createVerticalStrut(20));
        sections.forEach(this::addSection);
        add(menu, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        options.getElements().nextElement().doClick(0);
    }

    private void addSection(Section section) {
        MenuButton option = new MenuButton(section.title());
        option.addActionListener(event -> show(section));
        options.add(option);
        menu.add(option);
        menu.add(Box.createVerticalStrut(4));
        content.add(section, section.title());
    }

    private void show(Section section) {
        section.refresh();
        cards.show(content, section.title());
    }
}
