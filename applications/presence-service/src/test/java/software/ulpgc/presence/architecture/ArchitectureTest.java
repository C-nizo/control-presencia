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
