package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.model.Employee;
import software.ulpgc.presence.architecture.model.EmployeeId;
import software.ulpgc.presence.architecture.ports.out.EmployeeStore;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeStoreTest {
    @TempDir
    static Path directory;
    private static int databases = 0;
    private final Employee first = Employee.registered("U101", "Ada Example");
    private final Employee second = Employee.registered("U102", "Berto Example");

    static Stream<EmployeeStore> stores() {
        return Stream.of(new InMemoryEmployeeStore(), SqliteEmployeeStore.at(newDatabase()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void findsAddedEmployees(EmployeeStore store) {
        store.add(second);
        store.add(first);
        assertEquals(Optional.of(first), store.find(first.id()));
        assertEquals(Optional.empty(), store.find(new EmployeeId("U999")));
        assertEquals(List.of(first, second), store.findAll());
    }

    @ParameterizedTest
    @MethodSource("stores")
    void keepsTheOriginalWhenTheIdIsRepeated(EmployeeStore store) {
        assertTrue(store.add(first));
        assertFalse(store.add(Employee.registered("U101", "Other Example")));
        assertEquals(Optional.of(first), store.find(first.id()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void deactivatesWithoutRemoving(EmployeeStore store) {
        store.add(first);
        assertTrue(store.deactivate(first.id()));
        assertTrue(store.deactivate(first.id()));
        assertFalse(store.deactivate(second.id()));
        assertEquals(Optional.of(new Employee(first.id(), first.name(), false)), store.find(first.id()));
        assertFalse(store.add(first));
    }

    @Test
    void sqliteKeepsEmployeesAfterReopeningTheDatabase() {
        Path database = newDatabase();
        SqliteEmployeeStore.at(database).add(first);
        assertEquals(List.of(first), SqliteEmployeeStore.at(database).findAll());
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("employees.db");
    }
}
