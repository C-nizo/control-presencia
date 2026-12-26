package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.NamedSchedule;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SqliteScheduleStore implements ScheduleStore {
    private static final String INSERT = "INSERT INTO schedules (id, definition) VALUES (?, ?)";
    private static final String SELECT = "SELECT id, definition FROM schedules WHERE id = ?";
    private static final String SELECT_ALL = "SELECT id, definition FROM schedules ORDER BY rowid";
    private final SqliteDatabase database;
    private final JsonScheduleSerializer serializer = new JsonScheduleSerializer();

    public SqliteScheduleStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public void add(NamedSchedule schedule) {
        database.update(INSERT, schedule.id().value(), serializer.serialize(schedule));
    }

    @Override
    public Optional<NamedSchedule> find(ScheduleId id) {
        return database.query(SELECT, this::scheduleIn, id.value()).stream().findFirst();
    }

    @Override
    public List<NamedSchedule> findAll() {
        return database.query(SELECT_ALL, this::scheduleIn);
    }

    private NamedSchedule scheduleIn(ResultSet row) throws SQLException {
        return serializer.deserialize(new ScheduleId(row.getString("id")), row.getString("definition"));
    }
}
