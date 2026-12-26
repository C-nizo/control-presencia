package software.ulpgc.presence.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ArchitectureTest {
    private static final Path CORE = Path.of("src/main/java/software/ulpgc/presence/architecture");

    @Test
    void coreOnlyImportsTheJdkAndItself() throws IOException {
        List<String> imports = importsIn(CORE);
        assertFalse(imports.isEmpty());
        assertEquals(List.of(), imports.stream().filter(this::isExternal).toList());
    }

    @Test
    void modelDoesNotDependOnTheDomain() throws IOException {
        assertEquals(List.of(), importsIn(CORE.resolve("model")).stream().filter(line -> line.contains(".domain.")).toList());
    }

    @Test
    void inputAndOutputAdaptersAreIndependent() throws IOException {
        Path adapters = Path.of("src/main/java/software/ulpgc/presence/infrastructure/adapters");
        assertEquals(List.of(), importsIn(adapters.resolve("in")).stream().filter(line -> line.contains(".out.")).toList());
        assertEquals(List.of(), importsIn(adapters.resolve("out")).stream().filter(line -> line.contains(".in.")).toList());
    }

    private boolean isExternal(String line) {
        return !line.matches("import (static )?(java|software\\.ulpgc\\.presence\\.architecture)\\..*");
    }

    private List<String> importsIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(Files::isRegularFile)
                    .flatMap(this::linesOf)
                    .filter(line -> line.startsWith("import "))
                    .toList();
        }
    }

    private Stream<String> linesOf(Path file) {
        try {
            return Files.readAllLines(file).stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
