package com.justinhollis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileProfileRepositoryTest {
    @TempDir
    Path tempDirectory;

    @Test
    void createsDefaultProfileAndPreservesLegacyResultsPath() throws Exception {
        Path resultsFile = tempDirectory.resolve("brain-games-results.tsv");
        Files.writeString(resultsFile, "legacy results");
        FileProfileRepository repository = new FileProfileRepository(
                tempDirectory.resolve("profiles.tsv"), resultsFile);

        PlayerProfile defaultProfile = repository.getProfiles().get(0);

        assertEquals("Default Player", defaultProfile.getName());
        assertEquals(resultsFile, repository.getResultsPath(defaultProfile));
        assertEquals("legacy results", Files.readString(resultsFile));
    }

    @Test
    void persistsProfilesAndKeepsResultPathsIndependentWhenRenamed() {
        Path profilesFile = tempDirectory.resolve("profiles.tsv");
        Path defaultResults = tempDirectory.resolve("brain-games-results.tsv");
        FileProfileRepository repository = new FileProfileRepository(profilesFile, defaultResults);
        PlayerProfile defaultProfile = repository.getProfiles().get(0);
        PlayerProfile created = repository.createProfile("Alex");
        Path createdResults = repository.getResultsPath(created);

        assertNotEquals(defaultProfile.getId(), created.getId());
        assertNotEquals(defaultResults, createdResults);
        assertTrue(createdResults.getFileName().toString().contains(created.getId()));

        repository.renameProfile(created.getId(), "Alex Player");
        FileProfileRepository reloaded = new FileProfileRepository(profilesFile, defaultResults);

        assertEquals("Default Player", reloaded.getProfiles().get(0).getName());
        assertEquals("Alex Player", reloaded.getProfiles().get(1).getName());
        assertEquals(createdResults, reloaded.getResultsPath(reloaded.getProfiles().get(1)));
    }

    @Test
    void deletesProfileAndItsHistoryButKeepsAtLeastOneProfile() throws Exception {
        Path resultsFile = tempDirectory.resolve("brain-games-results.tsv");
        FileProfileRepository repository = new FileProfileRepository(
                tempDirectory.resolve("profiles.tsv"), resultsFile);
        PlayerProfile created = repository.createProfile("Guest");
        Path createdResults = repository.getResultsPath(created);
        Files.writeString(createdResults, "guest history");

        repository.deleteProfile(created.getId());

        assertEquals(1, repository.getProfiles().size());
        assertTrue(repository.getProfiles().stream()
                .anyMatch(profile -> "Default Player".equals(profile.getName())));
        assertTrue(Files.notExists(createdResults));
        assertThrows(IllegalStateException.class,
                () -> repository.deleteProfile(repository.getProfiles().get(0).getId()));
    }

    @Test
    void validatesProfileNamesAndMalformedRegistryRows() throws Exception {
        FileProfileRepository repository = new FileProfileRepository(
                tempDirectory.resolve("profiles.tsv"),
                tempDirectory.resolve("brain-games-results.tsv"));
        assertThrows(IllegalArgumentException.class, () -> repository.createProfile("  "));
        assertThrows(IllegalArgumentException.class,
                () -> repository.renameProfile("missing", "Valid"));

        Path malformed = tempDirectory.resolve("malformed.tsv");
        Files.writeString(malformed, "not-a-uuid\tbm90IGRlZmF1bHQ=");
        assertThrows(IllegalStateException.class, () -> new FileProfileRepository(
                malformed, tempDirectory.resolve("results.tsv")));
    }
}
