package software.ulpgc.presence.infrastructure.adapters.out;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqliteDatabase {
    private static final List<String> SCHEMA = List.of(
            """
            CREATE TABLE IF NOT EXISTS schedules (
                id TEXT PRIMARY KEY,
                definition TEXT NOT NULL,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""",
            """
            CREATE TABLE IF NOT EXISTS assignments (
                id TEXT PRIMARY KEY,
                employee_id TEXT NOT NULL,
                schedule_id TEXT NOT NULL REFERENCES schedules (id),
                start_date TEXT NOT NULL,
                end_date TEXT,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS holidays (
                date TEXT PRIMARY KEY,
                name TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS changes (
                position INTEGER PRIMARY KEY,
                action TEXT NOT NULL,
                subject TEXT NOT NULL,
                detail TEXT NOT NULL,
                recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""",
            """
            CREATE TRIGGER IF NOT EXISTS record_assignment_end AFTER UPDATE OF end_date ON assignments BEGIN
                INSERT INTO changes (action, subject, detail)
                VALUES ('ASSIGNMENT_ENDED', NEW.id, COALESCE(OLD.end_date, 'OPEN') || ' -> ' || NEW.end_date);
            END""",
            """
            CREATE TRIGGER IF NOT EXISTS record_holiday_addition AFTER INSERT ON holidays BEGIN
                INSERT INTO changes (action, subject, detail) VALUES ('HOLIDAY_ADDED', NEW.date, NEW.name);
            END""",
            """
            CREATE TRIGGER IF NOT EXISTS record_holiday_removal AFTER DELETE ON holidays BEGIN
                INSERT INTO changes (action, subject, detail) VALUES ('HOLIDAY_REMOVED', OLD.date, OLD.name);
            END"""
    );
    private final String url;

    private SqliteDatabase(Path file) {
        this.url = "jdbc:sqlite:" + file + "?journal_mode=WAL&busy_timeout=5000&foreign_keys=true";
    }

    public static SqliteDatabase at(Path file) {
        createParentOf(file.toAbsolutePath());
        SqliteDatabase database = new SqliteDatabase(file);
        SCHEMA.forEach(database::update);
        return database;
    }

    int update(String sql, Object... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Schedules database could not be updated", e);
        }
    }

    <T> List<T> query(String sql, RowReader<T> reader, Object... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters);
             ResultSet rows = statement.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rows.next()) result.add(reader.read(rows));
            return List.copyOf(result);
        } catch (SQLException e) {
            throw new IllegalStateException("Schedules database could not be read", e);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
        return statement;
    }

    private static void createParentOf(Path file) {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    interface RowReader<T> {
        T read(ResultSet row) throws SQLException;
    }
}
