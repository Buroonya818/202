package com.cpt202.backend.module7;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class Module7OwnershipBoundaryTest {

    @Test
    void module7ShouldOnlyOwnDisplayPagesNotSecondRoundCollection() throws IOException {
        Path module7Source = Path.of("src/main/java/com/cpt202/backend/module7");
        List<String> secondRoundReferences = Files.walk(module7Source)
            .filter(Files::isRegularFile)
            .filter(path -> path.toString().endsWith(".java"))
            .filter(path -> containsSecondRoundReference(path))
            .map(module7Source::relativize)
            .map(Path::toString)
            .sorted()
            .toList();

        assertThat(secondRoundReferences)
            .as("Module7 should only own Project Detail, Q&A, and Past Showcase display code")
            .isEmpty();
    }

    private boolean containsSecondRoundReference(Path path) {
        try {
            String source = Files.readString(path, StandardCharsets.UTF_8);
            return source.contains("SecondRound") || source.contains("secondRound") || source.contains("second-round");
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read " + path, exception);
        }
    }
}
