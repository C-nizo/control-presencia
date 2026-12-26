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
    private static final List<String> TABLES = List.of(
            """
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
            )""",
            """
            CREATE TABLE IF NOT EXISTS justifications (
                employee_id TEXT NOT NULL,
                type TEXT NOT NULL,
                date TEXT NOT NULL,
                start TEXT NOT NULL,
                duration TEXT NOT NULL,
                reason TEXT NOT NULL,
                ts TEXT NOT NULL,
                PRIMARY KEY (employee_id, type, date, start, duration)
            )"""
    );
    private final String url;

    private SqliteDatabase(Path file) {
        this.url = "jdbc:sqlite:" + file + "?journal_mode=WAL&busy_timeout=5000";
    }

    public static SqliteDatabase at(Path file) {
        createParentOf(file.toAbsolutePath());
        SqliteDatabase database = new SqliteDatabase(file);
        TABLES.forEach(database::update);
        return database;
    }

    int update(String sql, Object... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Presence database could not be updated", e);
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
            throw new IllegalStateException("Presence database could not be read", e);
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
