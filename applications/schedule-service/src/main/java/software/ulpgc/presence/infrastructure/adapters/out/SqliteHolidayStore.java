package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Holiday;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;

import java.time.LocalDate;
import java.util.List;

public class SqliteHolidayStore implements HolidayStore {
    private static final String INSERT = "INSERT INTO holidays (date, name) VALUES (?, ?) ON CONFLICT (date) DO NOTHING";
    private static final String DELETE = "DELETE FROM holidays WHERE date = ?";
    private static final String SELECT_ALL = "SELECT date, name FROM holidays ORDER BY date";
    private final SqliteDatabase database;

    public SqliteHolidayStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public boolean add(Holiday holiday) {
        return database.update(INSERT, holiday.date().toString(), holiday.name()) == 1;
    }

    @Override
    public boolean remove(LocalDate date) {
        return database.update(DELETE, date.toString()) == 1;
    }

    @Override
    public List<Holiday> findAll() {
        return database.query(SELECT_ALL, row -> new Holiday(LocalDate.parse(row.getString("date")), row.getString("name")));
    }
}
