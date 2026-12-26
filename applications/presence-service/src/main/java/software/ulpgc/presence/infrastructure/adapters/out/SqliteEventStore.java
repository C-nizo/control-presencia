package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EventStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class SqliteEventStore implements EventStore {
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS events (
                id TEXT PRIMARY KEY,
                employee_id TEXT NOT NULL,
                building_id TEXT NOT NULL,
                sequence INTEGER NOT NULL,
                ts TEXT NOT NULL,
                type TEXT NOT NULL,
                origin TEXT NOT NULL,
                received_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (employee_id, sequence)
            )""";
    private static final String INSERT = """
            INSERT INTO events (id, employee_id, building_id, sequence, ts, type, origin)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT DO NOTHING""";
    private static final String SELECT_BY_EMPLOYEE = "SELECT * FROM events WHERE employee_id = ? ORDER BY sequence";
    private final String url;

    private SqliteEventStore(Path database) {
        this.url = "jdbc:sqlite:" + database + "?journal_mode=WAL&busy_timeout=5000";
    }

    public static SqliteEventStore at(Path database) {
        createParentOf(database.toAbsolutePath());
        SqliteEventStore store = new SqliteEventStore(database);
        store.update(CREATE_TABLE);
        return store;
    }

    @Override
    public boolean add(TrackingEvent event) {
        return update(INSERT, event.id().value(), event.employee().value(), event.building().value(), event.sequence(),
                event.ts().toString(), event.type().name(), event.origin().name()) == 1;
    }

    @Override
    public EventHistory findHistoryOf(EmployeeId employee) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, SELECT_BY_EMPLOYEE, employee.value());
             ResultSet rows = statement.executeQuery()) {
            List<TrackingEvent> events = new ArrayList<>();
            while (rows.next()) events.add(eventIn(rows));
            return new EventHistory(employee, events);
        } catch (SQLException e) {
            throw new IllegalStateException("Events could not be loaded", e);
        }
    }

    private int update(String sql, Object... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Event could not be saved", e);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
        return statement;
    }

    private TrackingEvent eventIn(ResultSet row) throws SQLException {
        return new TrackingEvent(
                new TrackingEventId(row.getString("id")),
                new EmployeeId(row.getString("employee_id")),
                new BuildingId(row.getString("building_id")),
                row.getInt("sequence"),
                Instant.parse(row.getString("ts")),
                TrackingEvent.Type.valueOf(row.getString("type")),
                TrackingEvent.Origin.valueOf(row.getString("origin"))
        );
    }

    private static void createParentOf(Path database) {
        try {
            Files.createDirectories(database.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
