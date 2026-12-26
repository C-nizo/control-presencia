package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.EmployeeName;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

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

public class SqliteEmployeeStore implements EmployeeStore {
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS employees (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                registered_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                deactivated_at TEXT
            )""";
    private static final String INSERT = "INSERT INTO employees (id, name) VALUES (?, ?) ON CONFLICT (id) DO NOTHING";
    private static final String SELECT = "SELECT id, name, deactivated_at FROM employees WHERE id = ?";
    private static final String SELECT_ALL = "SELECT id, name, deactivated_at FROM employees ORDER BY id";
    private static final String DEACTIVATE = "UPDATE employees SET deactivated_at = COALESCE(deactivated_at, ?) WHERE id = ?";
    private final String url;

    private SqliteEmployeeStore(Path database) {
        this.url = "jdbc:sqlite:" + database + "?journal_mode=WAL&busy_timeout=5000";
    }

    public static SqliteEmployeeStore at(Path database) {
        createParentOf(database.toAbsolutePath());
        SqliteEmployeeStore store = new SqliteEmployeeStore(database);
        store.update(CREATE_TABLE);
        return store;
    }

    @Override
    public boolean add(Employee employee) {
        return update(INSERT, employee.id().value(), employee.name().value()) == 1;
    }

    @Override
    public Optional<Employee> find(EmployeeId id) {
        return query(SELECT, id.value()).stream().findFirst();
    }

    @Override
    public List<Employee> findAll() {
        return query(SELECT_ALL);
    }

    @Override
    public boolean deactivate(EmployeeId id, Instant instant) {
        return update(DEACTIVATE, instant.toString(), id.value()) == 1;
    }

    private int update(String sql, String... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Employees could not be saved", e);
        }
    }

    private List<Employee> query(String sql, String... parameters) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = prepare(connection, sql, parameters);
             ResultSet rows = statement.executeQuery()) {
            List<Employee> employees = new ArrayList<>();
            while (rows.next()) employees.add(employeeIn(rows));
            return List.copyOf(employees);
        } catch (SQLException e) {
            throw new IllegalStateException("Employees could not be loaded", e);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, String... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) statement.setString(i + 1, parameters[i]);
        return statement;
    }

    private Employee employeeIn(ResultSet rows) throws SQLException {
        return new Employee(
                new EmployeeId(rows.getString("id")),
                new EmployeeName(rows.getString("name")),
                Optional.ofNullable(rows.getString("deactivated_at")).map(Instant::parse)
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
