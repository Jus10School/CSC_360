package com.justinhollis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Stores local player profiles and maps each profile to its result file.
 *
 * <p>The existing result file belongs to the default profile, preserving game
 * history created before profiles were introduced.</p>
 */
public class FileProfileRepository {
    private static final String DEFAULT_PROFILE_ID = "default";
    private static final String DEFAULT_PROFILE_NAME = "Default Player";

    private final Path profileFile;
    private final Path defaultResultsFile;
    private final List<PlayerProfile> profiles = new ArrayList<>();

    /**
     * Loads profiles, creating the default profile when no profile file exists.
     *
     * @param profileFile path to the profile registry
     * @param defaultResultsFile path to the legacy/default player's result file
     * @throws IllegalArgumentException if either path is {@code null}
     * @throws UncheckedIOException if the profile registry cannot be read or written
     * @throws IllegalStateException if the registry contains malformed data
     */
    public FileProfileRepository(Path profileFile, Path defaultResultsFile) {
        if (profileFile == null || defaultResultsFile == null) {
            throw new IllegalArgumentException("Profile and result paths cannot be null.");
        }
        this.profileFile = profileFile;
        this.defaultResultsFile = defaultResultsFile;
        loadProfiles();
    }

    /**
     * Gets all profiles in the order they were stored.
     *
     * @return a copy of the profiles
     */
    public List<PlayerProfile> getProfiles() {
        return new ArrayList<>(profiles);
    }

    /**
     * Creates and persists a profile with a generated stable ID.
     *
     * @param name display name for the profile
     * @return the new profile
     * @throws IllegalArgumentException if the name is invalid
     * @throws UncheckedIOException if the profile registry cannot be written
     */
    public PlayerProfile createProfile(String name) {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID().toString(), validateName(name));
        List<PlayerProfile> updated = new ArrayList<>(profiles);
        updated.add(profile);
        saveProfiles(updated);
        return profile;
    }

    /**
     * Renames and persists a profile without changing its ID or results file.
     *
     * @param profileId ID of the profile to rename
     * @param name new display name
     * @return the renamed profile
     * @throws IllegalArgumentException if the name is invalid or profile is unknown
     * @throws UncheckedIOException if the profile registry cannot be written
     */
    public PlayerProfile renameProfile(String profileId, String name) {
        int index = findProfileIndex(profileId);
        PlayerProfile renamed = new PlayerProfile(profileId, validateName(name));
        List<PlayerProfile> updated = new ArrayList<>(profiles);
        updated.set(index, renamed);
        saveProfiles(updated);
        return renamed;
    }

    /**
     * Deletes a profile and its result file.
     *
     * @param profileId ID of the profile to delete
     * @throws IllegalArgumentException if the profile is unknown
     * @throws IllegalStateException if this is the last profile
     * @throws UncheckedIOException if profile data or its results cannot be deleted
     */
    public void deleteProfile(String profileId) {
        int index = findProfileIndex(profileId);
        if (profiles.size() == 1) {
            throw new IllegalStateException("At least one player profile must remain.");
        }

        PlayerProfile removed = profiles.get(index);
        Path resultsPath = getResultsPath(removed);
        List<PlayerProfile> updated = new ArrayList<>(profiles);
        updated.remove(index);
        saveProfiles(updated);
        try {
            Files.deleteIfExists(resultsPath);
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Profile was removed, but its results file could not be deleted.", exception);
        }
    }

    /**
     * Gets the results file assigned to a profile.
     *
     * @param profile profile whose result file is requested
     * @return the profile's result file path
     * @throws IllegalArgumentException if the profile is unknown
     */
    public Path getResultsPath(PlayerProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("Profile cannot be null.");
        }
        int index = findProfileIndex(profile.getId());
        PlayerProfile stored = profiles.get(index);
        if (DEFAULT_PROFILE_ID.equals(stored.getId())) {
            return defaultResultsFile;
        }
        String fileName = "brain-games-results-" + stored.getId() + ".tsv";
        return defaultResultsFile.resolveSibling(fileName);
    }

    private void loadProfiles() {
        if (Files.exists(profileFile)) {
            try {
                List<String> lines = Files.readAllLines(profileFile, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    PlayerProfile profile = parseProfile(lines.get(i), i + 1);
                    if (containsId(profile.getId())) {
                        throw new IllegalStateException(
                                "Duplicate profile ID in " + profileFile + " at line " + (i + 1));
                    }
                    profiles.add(profile);
                }
            } catch (IOException exception) {
                throw new UncheckedIOException(
                        "Could not read player profiles from " + profileFile, exception);
            }
        }
        if (profiles.isEmpty()) {
            profiles.add(new PlayerProfile(DEFAULT_PROFILE_ID, DEFAULT_PROFILE_NAME));
            saveProfiles(profiles);
        }
    }

    private PlayerProfile parseProfile(String line, int lineNumber) {
        try {
            String[] fields = line.split("\t", -1);
            if (fields.length != 2 || !isValidId(fields[0])) {
                throw new IllegalArgumentException("Expected a valid ID and encoded name.");
            }
            String name = new String(Base64.getDecoder().decode(fields[1]), StandardCharsets.UTF_8);
            return new PlayerProfile(fields[0], validateName(name));
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "Invalid player profile in " + profileFile + " at line " + lineNumber,
                    exception);
        }
    }

    private void saveProfiles(List<PlayerProfile> updated) {
        List<PlayerProfile> profilesToSave = new ArrayList<>(updated);
        Path parent = profileFile.toAbsolutePath().getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = new ArrayList<>();
            for (PlayerProfile profile : profilesToSave) {
                String encodedName = Base64.getEncoder().encodeToString(
                        profile.getName().getBytes(StandardCharsets.UTF_8));
                lines.add(profile.getId() + "\t" + encodedName);
            }
            Files.write(profileFile, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            profiles.clear();
            profiles.addAll(profilesToSave);
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Could not save player profiles to " + profileFile, exception);
        }
    }

    private int findProfileIndex(String profileId) {
        for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).getId().equals(profileId)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown player profile: " + profileId);
    }

    private boolean containsId(String profileId) {
        for (PlayerProfile profile : profiles) {
            if (profile.getId().equals(profileId)) {
                return true;
            }
        }
        return false;
    }

    private String validateName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Profile name cannot be empty.");
        }
        String normalized = name.trim();
        if (normalized.isEmpty() || normalized.length() > 40
                || normalized.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    "Profile name must contain 1 to 40 printable characters.");
        }
        return normalized;
    }

    private boolean isValidId(String id) {
        if (DEFAULT_PROFILE_ID.equals(id)) {
            return true;
        }
        try {
            return UUID.fromString(id).toString().equals(id);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
