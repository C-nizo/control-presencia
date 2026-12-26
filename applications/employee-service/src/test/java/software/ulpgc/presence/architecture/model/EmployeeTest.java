package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeTest {
    @Test
    void startsActiveWithACleanName() {
        Employee employee = Employee.registered("U101", "  Ada Example ");
        assertTrue(employee.active());
        assertEquals("Ada Example", employee.name().value());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A", "u101", "U 101", "U101/x", "ABCDEFGHIJKLMNOPQRSTU"})
    void rejectsInvalidIds(String id) {
        assertThrows(IllegalArgumentException.class, () -> new EmployeeId(id));
    }

    @Test
    void rejectsEmptyAndLongNames() {
        assertThrows(IllegalArgumentException.class, () -> new EmployeeName("  "));
        assertThrows(IllegalArgumentException.class, () -> new EmployeeName("x".repeat(81)));
    }
}
