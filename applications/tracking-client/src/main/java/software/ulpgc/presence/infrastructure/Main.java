package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.operations.ClockingOperation;
import software.ulpgc.presence.architecture.ports.out.TrackingService;
import software.ulpgc.presence.infrastructure.adapters.in.ClockingView;
import software.ulpgc.presence.infrastructure.adapters.out.HttpTrackingService;
import software.ulpgc.presence.infrastructure.adapters.out.JsonHttpClient;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZoneId;

public class Main {
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Configuration configuration = Configuration.from(Path.of(args[0]));
        BuildingId building = new BuildingId(configuration.buildingId());
        TrackingService service = new HttpTrackingService(new JsonHttpClient(HttpClient.newHttpClient(), configuration.servicesUrl(), TIMEOUT));
        SwingUtilities.invokeLater(() -> open(new ClockingView(new ClockingOperation(service, building), building, ZoneId.systemDefault())));
    }

    private static void open(ClockingView view) {
        JFrame window = new JFrame("Punto de fichaje");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(view);
        window.pack();
        window.setMinimumSize(new Dimension(560, 520));
        window.setLocationByPlatform(true);
        window.setVisible(true);
    }
}
