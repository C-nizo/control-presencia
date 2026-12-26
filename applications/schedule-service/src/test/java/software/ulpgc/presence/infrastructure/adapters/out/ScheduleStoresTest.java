package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.model.*;
import software.ulpgc.presence.architecture.ports.out.AssignmentStore;
import software.ulpgc.presence.architecture.ports.out.HolidayStore;
import software.ulpgc.presence.architecture.ports.out.ScheduleStore;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static org.junit.jupiter.api.Assertions.*;

class ScheduleStoresTest {
    @TempDir
    static Path directory;
    private static final LocalDate DATE = LocalDate.of(2027, 1, 4);
    private static final EmployeeId EMPLOYEE = new EmployeeId("U101");
    private static final NamedSchedule OFFICE = new NamedSchedule(new ScheduleId("office"), "Office", false, new ContinuousSchedule(Workdays.between(MONDAY, FRIDAY), TimeSlot.between("08:00", "16:00")));
    private static int databases = 0;

    record Stores(ScheduleStore schedules, AssignmentStore assignments, HolidayStore holidays) {
        static Stores in(SqliteDatabase database) {
            return new Stores(new SqliteScheduleStore(database), new SqliteAssignmentStore(database), new SqliteHolidayStore(database));
        }
    }

    static Stream<Stores> stores() {
        return Stream.of(
                new Stores(new InMemoryScheduleStore(), new InMemoryAssignmentStore(), new InMemoryHolidayStore()),
                Stores.in(SqliteDatabase.at(newDatabase()))
        );
    }

    @ParameterizedTest
    @MethodSource("stores")
    void findsSchedules(Stores stores) {
        stores.schedules.add(OFFICE);
        assertEquals(Optional.of(OFFICE), stores.schedules.find(OFFICE.id()));
        assertEquals(Optional.empty(), stores.schedules.find(new ScheduleId("unknown")));
        assertEquals(List.of(OFFICE), stores.schedules.findAll());
    }

    @ParameterizedTest
    @MethodSource("stores")
    void findsAssignmentsOfAnEmployeeInOrder(Stores stores) {
        stores.schedules.add(OFFICE);
        Assignment later = assignment("later", EMPLOYEE, Period.startingOn(DATE.plusDays(10)));
        Assignment earlier = assignment("earlier", EMPLOYEE, new Period(DATE, DATE.plusDays(9)));
        assertTrue(stores.assignments.add(later, 0));
        assertTrue(stores.assignments.add(earlier, 1));
        assertTrue(stores.assignments.add(assignment("other", new EmployeeId("U102"), Period.startingOn(DATE)), 0));
        assertEquals(List.of(earlier, later), stores.assignments.findOf(EMPLOYEE));
        assertEquals(Optional.of(later), stores.assignments.find(later.id()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void updatesTheEndOfAnAssignment(Stores stores) {
        stores.schedules.add(OFFICE);
        Assignment open = assignment("open", EMPLOYEE, Period.startingOn(DATE));
        stores.assignments.add(open, 0);
        stores.assignments.updatePeriod(open.closedOn(DATE.plusDays(3)));
        assertEquals(Optional.of(open.closedOn(DATE.plusDays(3))), stores.assignments.find(open.id()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void acceptsOnlyOneOfManySimultaneousAssignments(Stores stores) throws Exception {
        stores.schedules.add(OFFICE);
        List<Callable<Boolean>> additions = IntStream.range(0, 8)
                .<Callable<Boolean>>mapToObj(i -> () -> stores.assignments.add(assignment("assignment-" + i, EMPLOYEE, Period.startingOn(DATE)), 0))
                .toList();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            int accepted = 0;
            for (Future<Boolean> addition : executor.invokeAll(additions)) if (addition.get()) accepted++;
            assertEquals(1, accepted);
        }
    }

    @ParameterizedTest
    @MethodSource("stores")
    void keepsOneHolidayPerDate(Stores stores) {
        Holiday holiday = new Holiday(DATE, "Example day");
        assertTrue(stores.holidays.add(holiday));
        assertFalse(stores.holidays.add(new Holiday(DATE, "Other")));
        assertEquals(List.of(holiday), stores.holidays.findAll());
        assertTrue(stores.holidays.remove(DATE));
        assertFalse(stores.holidays.remove(DATE));
    }

    @Test
    void sqliteKeepsDataAfterReopeningTheDatabase() {
        Path file = newDatabase();
        Stores before = Stores.in(SqliteDatabase.at(file));
        Assignment assignment = assignment("open", EMPLOYEE, Period.startingOn(DATE));
        before.schedules.add(OFFICE);
        before.assignments.add(assignment, 0);
        before.holidays.add(new Holiday(DATE, "Example day"));
        Stores after = Stores.in(SqliteDatabase.at(file));
        assertEquals(List.of(OFFICE), after.schedules.findAll());
        assertEquals(List.of(assignment), after.assignments.findOf(EMPLOYEE));
        assertEquals(1, after.holidays.findAll().size());
    }

    @Test
    void sqliteRecordsEveryChangeOfAssignmentsAndHolidays() {
        SqliteDatabase database = SqliteDatabase.at(newDatabase());
        Stores stores = Stores.in(database);
        Assignment open = assignment("open", EMPLOYEE, Period.startingOn(DATE));
        stores.schedules.add(OFFICE);
        stores.assignments.add(open, 0);
        stores.assignments.updatePeriod(open.closedOn(DATE.plusDays(3)));
        stores.assignments.updatePeriod(open.closedOn(DATE.plusDays(1)));
        stores.holidays.add(new Holiday(DATE, "Example day"));
        stores.holidays.add(new Holiday(DATE, "Repeated"));
        stores.holidays.remove(DATE);
        stores.holidays.remove(DATE);
        assertEquals(List.of(
                "ASSIGNMENT_ENDED open OPEN -> 2027-01-07",
                "ASSIGNMENT_ENDED open 2027-01-07 -> 2027-01-05",
                "HOLIDAY_ADDED 2027-01-04 Example day",
                "HOLIDAY_REMOVED 2027-01-04 Example day"
        ), changesIn(database));
    }

    private List<String> changesIn(SqliteDatabase database) {
        return database.query("SELECT * FROM changes ORDER BY position",
                row -> row.getString("action") + " " + row.getString("subject") + " " + row.getString("detail"));
    }

    private Assignment assignment(String id, EmployeeId employee, Period period) {
        return new Assignment(new AssignmentId(id), employee, OFFICE.id(), period);
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("schedules.db");
    }
}
