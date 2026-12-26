package software.ulpgc.presence.architecture.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuildingTest {
    @Test
    void startsActiveWithACleanName() {
        Building building = Building.registered("A101", "  Main Example ");
        assertTrue(building.active());
        assertEquals("Main Example", building.name().value());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A", "a101", "A 101", "A101/x", "ABCDEFGHIJKLMNOPQRSTU"})
    void rejectsInvalidIds(String id) {
        assertThrows(IllegalArgumentException.class, () -> new BuildingId(id));
    }

    @Test
    void rejectsEmptyAndLongNames() {
        assertThrows(IllegalArgumentException.class, () -> new BuildingName("  "));
        assertThrows(IllegalArgumentException.class, () -> new BuildingName("x".repeat(81)));
    }
}
