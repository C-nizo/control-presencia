package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.presence.architecture.model.Building;
import software.ulpgc.presence.architecture.model.BuildingId;
import software.ulpgc.presence.architecture.ports.out.BuildingStore;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BuildingStoreTest {
    @TempDir
    static Path directory;
    private static int databases = 0;
    private final Building first = Building.registered("A101", "Main Example");
    private final Building second = Building.registered("A102", "Annex Example");

    static Stream<BuildingStore> stores() {
        return Stream.of(new InMemoryBuildingStore(), SqliteBuildingStore.at(newDatabase()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void findsAddedBuildings(BuildingStore store) {
        store.add(second);
        store.add(first);
        assertEquals(Optional.of(first), store.find(first.id()));
        assertEquals(Optional.empty(), store.find(new BuildingId("A999")));
        assertEquals(List.of(first, second), store.findAll());
    }

    @ParameterizedTest
    @MethodSource("stores")
    void keepsTheOriginalWhenTheIdIsRepeated(BuildingStore store) {
        assertTrue(store.add(first));
        assertFalse(store.add(Building.registered("A101", "Other Example")));
        assertEquals(Optional.of(first), store.find(first.id()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void deactivatesWithoutRemoving(BuildingStore store) {
        store.add(first);
        assertTrue(store.deactivate(first.id()));
        assertTrue(store.deactivate(first.id()));
        assertFalse(store.deactivate(second.id()));
        assertEquals(Optional.of(new Building(first.id(), first.name(), false)), store.find(first.id()));
        assertFalse(store.add(first));
    }

    @Test
    void sqliteKeepsBuildingsAfterReopeningTheDatabase() {
        Path database = newDatabase();
        SqliteBuildingStore.at(database).add(first);
        assertEquals(List.of(first), SqliteBuildingStore.at(database).findAll());
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("buildings.db");
    }
}
