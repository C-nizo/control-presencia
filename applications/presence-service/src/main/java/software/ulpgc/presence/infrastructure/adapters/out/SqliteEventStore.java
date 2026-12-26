package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.EventStore;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;

public class SqliteEventStore implements EventStore {
    private static final String INSERT = """
            INSERT INTO events (id, employee_id, building_id, sequence, ts, type, origin)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT DO NOTHING""";
    private static final String SELECT_BY_EMPLOYEE = "SELECT * FROM events WHERE employee_id = ? ORDER BY sequence";
    private final SqliteDatabase database;

    public SqliteEventStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public boolean add(TrackingEvent event) {
        return database.update(INSERT, event.id().value(), event.employee().value(), event.building().value(), event.sequence(),
                event.ts().toString(), event.type().name(), event.origin().name()) == 1;
    }

    @Override
    public EventHistory findHistoryOf(EmployeeId employee) {
        return new EventHistory(employee, database.query(SELECT_BY_EMPLOYEE, this::eventIn, employee.value()));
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
}
