package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.architecture.operations.PresenceOperation;
import software.ulpgc.presence.infrastructure.adapters.in.PresenceView;
import software.ulpgc.presence.infrastructure.adapters.out.HttpEmployeeService;
import software.ulpgc.presence.infrastructure.adapters.out.HttpPresenceService;
import software.ulpgc.presence.infrastructure.adapters.out.JsonHttpClient;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

public class Main {
    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final int MINIMUM_HEIGHT = 680;

    static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Configuration configuration = Configuration.from(Path.of(args[0]));
        JsonHttpClient client = new JsonHttpClient(HttpClient.newHttpClient(), configuration.servicesUrl(), TIMEOUT);
        PresenceOperation presence = new PresenceOperation(new HttpEmployeeService(client), new HttpPresenceService(client));
        Clock clock = Clock.system(ZoneId.of(configuration.zone()));
        SwingUtilities.invokeLater(() -> open(new PresenceView(presence, clock)));
    }

    private static void open(PresenceView view) {
        JFrame window = new JFrame("Consulta de presencia");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(view);
        window.pack();
        window.setMinimumSize(new Dimension(window.getWidth(), MINIMUM_HEIGHT));
        window.setLocationByPlatform(true);
        window.setVisible(true);
    }
}
