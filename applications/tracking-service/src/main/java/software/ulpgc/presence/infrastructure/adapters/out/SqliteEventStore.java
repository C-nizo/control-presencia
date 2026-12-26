package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.Clocking;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.model.TrackingEventId;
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
import java.util.Optional;

public class SqliteEventStore implements EventStore {
    private static final String CREATE_EVENTS = """
            CREATE TABLE IF NOT EXISTS events (
                position INTEGER PRIMARY KEY,
                id TEXT NOT NULL UNIQUE,
                employee_id TEXT NOT NULL,
                building_id TEXT NOT NULL,
                sequence INTEGER NOT NULL,
                ts TEXT NOT NULL,
                type TEXT NOT NULL,
                origin TEXT NOT NULL,
                recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (employee_id, sequence)
            )""";
    private static final String CREATE_PENDING_EVENTS = """
            CREATE TABLE IF NOT EXISTS pending_events (
                event_id TEXT PRIMARY KEY REFERENCES events (id)
            )""";
    private static final String INSERT = """
            INSERT INTO events (id, employee_id, building_id, sequence, ts, type, origin)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (employee_id, sequence) DO NOTHING""";
    private static final String INSERT_PENDING = "INSERT INTO pending_events (event_id) VALUES (?)";
    private static final String DELETE_PENDING = "DELETE FROM pending_events WHERE event_id = ?";
    private static final String SELECT_LAST = "SELECT * FROM events WHERE employee_id = ? ORDER BY sequence DESC LIMIT 1";
    private static final String SELECT_BY_EMPLOYEE = "SELECT * FROM events WHERE employee_id = ? ORDER BY sequence";
    private static final String SELECT_PENDING = "SELECT events.* FROM events JOIN pending_events ON event_id = id ORDER BY position";
    private final String url;

    private SqliteEventStore(Path database) {
        this.url = "jdbc:sqlite:" + database + "?journal_mode=WAL&busy_timeout=5000&foreign_keys=true";
    }

    public static SqliteEventStore at(Path database) {
        createParentOf(database.toAbsolutePath());
        SqliteEventStore store = new SqliteEventStore(database);
        store.update(CREATE_EVENTS);
        store.update(CREATE_PENDING_EVENTS);
        return store;
    }

    @Override
    public boolean add(TrackingEvent event) {
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setAutoCommit(false);
            boolean added = insert(connection, event);
            if (added) update(connection, INSERT_PENDING, event.id().value());
            connection.commit();
            return added;
        } catch (SQLException e) {
            throw new IllegalStateException("Event could not be saved", e);
        }
    }

    @Override
    public Optional<TrackingEvent> findLastOf(EmployeeId employee) {
        return query(SELECT_LAST, employee.value()).stream().findFirst();
    }

    @Override
    public List<TrackingEvent> findOf(EmployeeId employee) {
        return query(SELECT_BY_EMPLOYEE, employee.value());
    }

    @Override
    public List<TrackingEvent> findPending() {
        return query(SELECT_PENDING);
    }

    @Override
    public void markPublished(TrackingEventId id) {
        update(DELETE_PENDING, id.value());
    }

    private boolean insert(Connection connection, TrackingEvent event) throws SQLException {
        Clocking clocking = event.clocking();
        return update(connection, INSERT, event.id().value(), clocking.employee().value(), clocking.building().value(),
                event.sequence(), clocking.ts().toString(), clocking.type().name(), clocking.origin().name()) == 1;
    }

    private void update(String sql, Object... parameters) {
        try (Connection connection = DriverManager.getConnection(url)) {
            update(connection, sql, parameters);
        } catch (SQLException e) {
            throw new IllegalStateException("Events could not be updated", e);
        }
    }

    private int update(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, parameters)) {
            return statement.executeUpdate();
        }
    }

    private List<TrackingEvent> query(String sql, Object... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters);
             ResultSet rows = statement.executeQuery()) {
            List<TrackingEvent> events = new ArrayList<>();
            while (rows.next()) events.add(eventIn(rows));
            return List.copyOf(events);
        } catch (SQLException e) {
            throw new IllegalStateException("Events could not be loaded", e);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
        return statement;
    }

    private TrackingEvent eventIn(ResultSet row) throws SQLException {
        return new TrackingEvent(new TrackingEventId(row.getString("id")), row.getInt("sequence"), clockingIn(row));
    }

    private Clocking clockingIn(ResultSet row) throws SQLException {
        return new Clocking(
                new EmployeeId(row.getString("employee_id")),
                new BuildingId(row.getString("building_id")),
                Instant.parse(row.getString("ts")),
                Clocking.Type.valueOf(row.getString("type")),
                Clocking.Origin.valueOf(row.getString("origin"))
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
