package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.EmployeeTrack;
import software.ulpgc.presence.architecture.ports.in.ClockingInteraction;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.time.ZoneId;

public class ClockingView extends JPanel {
    private final JPanel content = new JPanel(new GridBagLayout());
    private final ClockingInteraction clockings;
    private final EventText texts;

    public ClockingView(ClockingInteraction clockings, BuildingId building, ZoneId zone) {
        this.clockings = clockings;
        this.texts = new EventText(zone);
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(640, 560));
        content.setBackground(Theme.BACKGROUND);
        add(header(building), BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        showIdentification();
    }

    private JPanel header(BuildingId building) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.ACCENT);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        header.add(Theme.label("Punto de fichaje", Font.BOLD, 20, Color.WHITE), BorderLayout.WEST);
        header.add(Theme.label("Edificio " + building.value(), Font.PLAIN, 15, Color.WHITE), BorderLayout.EAST);
        return header;
    }

    private void showIdentification() {
        show(new IdentificationPanel(clockings, this::showClocking));
    }

    private void showClocking(EmployeeTrack track) {
        show(new ClockingPanel(track, clockings, texts, this::showIdentification));
    }

    private void show(JComponent screen) {
        content.removeAll();
        content.add(screen);
        content.revalidate();
        content.repaint();
    }
}
