package software.ulpgc.presence.infrastructure;

import software.ulpgc.presence.architecture.operations.AssignmentOperation;
import software.ulpgc.presence.architecture.operations.DirectoryOperation;
import software.ulpgc.presence.architecture.operations.HolidayOperation;
import software.ulpgc.presence.architecture.operations.ManualClockingOperation;
import software.ulpgc.presence.architecture.operations.ScheduleOperation;
import software.ulpgc.presence.architecture.ports.in.AdminInteractions;
import software.ulpgc.presence.architecture.ports.out.ScheduleService;
import software.ulpgc.presence.infrastructure.adapters.in.AdminView;
import software.ulpgc.presence.infrastructure.adapters.in.ConfirmationDialog;
import software.ulpgc.presence.infrastructure.adapters.out.HttpAssignmentService;
import software.ulpgc.presence.infrastructure.adapters.out.HttpDirectory;
import software.ulpgc.presence.infrastructure.adapters.out.HttpHolidayService;
import software.ulpgc.presence.infrastructure.adapters.out.HttpScheduleService;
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
        AdminInteractions interactions = interactionsUsing(new JsonHttpClient(HttpClient.newHttpClient(), configuration.servicesUrl(), TIMEOUT));
        ZoneId zone = ZoneId.of(configuration.zone());
        SwingUtilities.invokeLater(() -> open(new AdminView(interactions, new ConfirmationDialog(), zone)));
    }

    private static AdminInteractions interactionsUsing(JsonHttpClient client) {
        ScheduleService schedules = new HttpScheduleService(client);
        return new AdminInteractions(
                new DirectoryOperation(HttpDirectory.ofEmployees(client)),
                new DirectoryOperation(HttpDirectory.ofBuildings(client)),
                new ScheduleOperation(schedules),
                new AssignmentOperation(new HttpAssignmentService(client), schedules),
                new HolidayOperation(new HttpHolidayService(client)),
                new ManualClockingOperation(new HttpTrackingService(client))
        );
    }

    private static void open(AdminView view) {
        JFrame window = new JFrame("Administración de presencia");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(view);
        window.pack();
        window.setMinimumSize(new Dimension(1020, 620));
        window.setLocationByPlatform(true);
        window.setVisible(true);
    }
}
