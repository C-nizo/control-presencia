package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Incident;
import software.ulpgc.presence.architecture.model.IncidentType;
import software.ulpgc.presence.architecture.model.Justification;
import software.ulpgc.presence.architecture.model.Justifications;
import software.ulpgc.presence.architecture.ports.out.JustificationStore;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public class SqliteJustificationStore implements JustificationStore {
    private static final String INSERT = """
            INSERT INTO justifications (employee_id, type, date, start, duration, reason, ts)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT DO NOTHING""";
    private static final String SELECT_BY_EMPLOYEE = "SELECT * FROM justifications WHERE employee_id = ?";
    private final SqliteDatabase database;

    public SqliteJustificationStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public boolean add(Justification justification) {
        Incident incident = justification.incident();
        return database.update(INSERT, justification.employee().value(), incident.type().name(), incident.date().toString(),
                incident.start().toString(), incident.duration().toString(), justification.reason(), justification.ts().toString()) == 1;
    }

    @Override
    public Justifications findOf(EmployeeId employee) {
        return new Justifications(database.query(SELECT_BY_EMPLOYEE, this::justificationIn, employee.value()));
    }

    private Justification justificationIn(ResultSet row) throws SQLException {
        Incident incident = new Incident(
                IncidentType.valueOf(row.getString("type")),
                LocalDate.parse(row.getString("date")),
                Instant.parse(row.getString("start")),
                Duration.parse(row.getString("duration"))
        );
        return new Justification(new EmployeeId(row.getString("employee_id")), incident, row.getString("reason"), Instant.parse(row.getString("ts")));
    }
}
