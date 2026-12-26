package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.model.BuildingName;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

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
import java.util.Optional;

public class SqliteBuildingStore implements BuildingStore {
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS buildings (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                active INTEGER NOT NULL,
                registered_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                deactivated_at TEXT
            )""";
    private static final String INSERT = "INSERT INTO buildings (id, name, active) VALUES (?, ?, 1) ON CONFLICT (id) DO NOTHING";
    private static final String SELECT = "SELECT id, name, active FROM buildings WHERE id = ?";
    private static final String SELECT_ALL = "SELECT id, name, active FROM buildings ORDER BY id";
    private static final String DEACTIVATE = "UPDATE buildings SET active = 0, deactivated_at = COALESCE(deactivated_at, CURRENT_TIMESTAMP) WHERE id = ?";
    private final String url;

    private SqliteBuildingStore(Path database) {
        this.url = "jdbc:sqlite:" + database + "?journal_mode=WAL&busy_timeout=5000";
    }

    public static SqliteBuildingStore at(Path database) {
        createParentOf(database.toAbsolutePath());
        SqliteBuildingStore store = new SqliteBuildingStore(database);
        store.update(CREATE_TABLE);
        return store;
    }

    @Override
    public boolean add(Building building) {
        return update(INSERT, building.id().value(), building.name().value()) == 1;
    }

    @Override
    public Optional<Building> find(BuildingId id) {
        return query(SELECT, id.value()).stream().findFirst();
    }

    @Override
    public List<Building> findAll() {
        return query(SELECT_ALL);
    }

    @Override
    public boolean deactivate(BuildingId id) {
        return update(DEACTIVATE, id.value()) == 1;
    }

    private int update(String sql, String... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Buildings could not be saved", e);
        }
    }

    private List<Building> query(String sql, String... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters);
             ResultSet rows = statement.executeQuery()) {
            List<Building> buildings = new ArrayList<>();
            while (rows.next()) buildings.add(buildingIn(rows));
            return List.copyOf(buildings);
        } catch (SQLException e) {
            throw new IllegalStateException("Buildings could not be loaded", e);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, String... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) statement.setString(i + 1, parameters[i]);
        return statement;
    }

    private Building buildingIn(ResultSet rows) throws SQLException {
        return new Building(new BuildingId(rows.getString("id")), new BuildingName(rows.getString("name")), rows.getBoolean("active"));
    }

    private static void createParentOf(Path database) {
        try {
            Files.createDirectories(database.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
