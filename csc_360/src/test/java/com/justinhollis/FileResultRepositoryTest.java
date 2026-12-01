package com.justinhollis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileResultRepositoryTest {
    @TempDir
    Path tempDirectory;

    @Test
    void savesAndLoadsResults() throws Exception {
        Path file = tempDirectory.resolve("nested/results.tsv");
        FileResultRepository repository = new FileResultRepository(file.toString());
        GameResult result = new GameResult(
                "Reaction Time",
                245.0,
                "ms",
                245L,
                LocalDateTime.of(2026, 12, 1, 16, 30));

        repository.saveResult(result);
        List<GameResult> loaded = repository.getAllResults();

        assertEquals(1, loaded.size());
        assertEquals("Reaction Time", loaded.get(0).getGameName());
        assertEquals(245.0, loaded.get(0).getScore());
        assertEquals("ms", loaded.get(0).getScoreUnit());
        assertEquals(245L, loaded.get(0).getDuration());
    }

    @Test
    void missingFileProducesEmptyList() {
        FileResultRepository repository =
                new FileResultRepository(tempDirectory.resolve("missing.tsv").toString());
        assertTrue(repository.getAllResults().isEmpty());
    }

    @Test
    void rejectsNullPathAndResult() {
        assertThrows(IllegalArgumentException.class, () -> new FileResultRepository(""));
        FileResultRepository repository =
                new FileResultRepository(tempDirectory.resolve("results.tsv").toString());
        assertThrows(IllegalArgumentException.class, () -> repository.saveResult(null));
    }

    @Test
    void rejectsMalformedStoredResult() throws Exception {
        Path file = tempDirectory.resolve("malformed.tsv");
        Files.write(file, List.of("only-one-field"), StandardCharsets.UTF_8);
        FileResultRepository repository = new FileResultRepository(file.toString());

        assertThrows(IllegalStateException.class, repository::getAllResults);
    }
}
