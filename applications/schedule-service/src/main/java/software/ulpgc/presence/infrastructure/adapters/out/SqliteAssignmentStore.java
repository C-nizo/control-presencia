package software.ulpgc.presence.infrastructure.adapters.out;

import software.ulpgc.presence.architecture.model.Assignment;
import software.ulpgc.presence.architecture.model.AssignmentId;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.model.Period;
import software.ulpgc.presence.architecture.model.ScheduleId;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class SqliteAssignmentStore implements AssignmentStore {
    private static final String INSERT = """
            INSERT INTO assignments (id, employee_id, schedule_id, start_date, end_date)
            SELECT ?, ?, ?, ?, ?
            WHERE (SELECT COUNT(*) FROM assignments WHERE employee_id = ?) = ?""";
    private static final String UPDATE_PERIOD = "UPDATE assignments SET end_date = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
    private static final String SELECT = "SELECT * FROM assignments WHERE id = ?";
    private static final String SELECT_BY_EMPLOYEE = "SELECT * FROM assignments WHERE employee_id = ? ORDER BY start_date";
    private final SqliteDatabase database;

    public SqliteAssignmentStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public boolean add(Assignment assignment, int previousAssignments) {
        String employee = assignment.employee().value();
        return database.update(INSERT, assignment.id().value(), employee, assignment.schedule().value(),
                assignment.period().start().toString(), endOf(assignment.period()), employee, previousAssignments) == 1;
    }

    @Override
    public void updatePeriod(Assignment assignment) {
        database.update(UPDATE_PERIOD, endOf(assignment.period()), assignment.id().value());
    }

    @Override
    public Optional<Assignment> find(AssignmentId id) {
        return database.query(SELECT, this::assignmentIn, id.value()).stream().findFirst();
    }

    @Override
    public List<Assignment> findOf(EmployeeId employee) {
        return database.query(SELECT_BY_EMPLOYEE, this::assignmentIn, employee.value());
    }

    private Assignment assignmentIn(ResultSet row) throws SQLException {
        return new Assignment(
                new AssignmentId(row.getString("id")),
                new EmployeeId(row.getString("employee_id")),
                new ScheduleId(row.getString("schedule_id")),
                periodIn(row)
        );
    }

    private Period periodIn(ResultSet row) throws SQLException {
        LocalDate start = LocalDate.parse(row.getString("start_date"));
        return Optional.ofNullable(row.getString("end_date"))
                .map(end -> new Period(start, LocalDate.parse(end)))
                .orElseGet(() -> Period.startingOn(start));
    }

    private String endOf(Period period) {
        return period.isOpen() ? null : period.end().toString();
    }
}
