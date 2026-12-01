package com.justinhollis;

import java.time.LocalDateTime;

/**
 * Immutable data record representing the outcome of one completed game.
 */
public class GameResult {
    private final String gameName;
    private final double score;
    private final String scoreUnit;
    private final long duration;
    private final LocalDateTime datePlayed;

    /**
     * Creates a result with the current date and time.
     *
     * @param gameName name of the game
     * @param score numeric score
     * @param scoreUnit unit associated with {@code score}
     * @param duration game duration in milliseconds
     * @throws IllegalArgumentException if a required value is empty or invalid
     */
    public GameResult(String gameName, double score, String scoreUnit, long duration) {
        this(gameName, score, scoreUnit, duration, LocalDateTime.now());
    }

    /**
     * Creates a result with an explicit play date.
     *
     * @param gameName name of the game
     * @param score numeric score
     * @param scoreUnit unit associated with {@code score}
     * @param duration game duration in milliseconds
     * @param datePlayed date and time when the game was played
     * @throws IllegalArgumentException if a required value is empty or invalid
     */
    GameResult(String gameName, double score, String scoreUnit, long duration, LocalDateTime datePlayed) {
        if (gameName == null || gameName.trim().isEmpty()) {
            throw new IllegalArgumentException("Game name cannot be empty.");
        }
        if (scoreUnit == null || scoreUnit.trim().isEmpty()) {
            throw new IllegalArgumentException("Score unit cannot be empty.");
        }
        if (!Double.isFinite(score) || duration < 0L || datePlayed == null) {
            throw new IllegalArgumentException("Score, duration, and date must be valid.");
        }
        this.gameName = gameName;
        this.score = score;
        this.scoreUnit = scoreUnit;
        this.duration = duration;
        this.datePlayed = datePlayed;
    }

    /**
     * @return the game's display name
     */
    public String getGameName() {
        return gameName;
    }

    /**
     * @return the numeric score
     */
    public double getScore() {
        return score;
    }

    /**
     * @return the score unit, such as {@code "points"} or {@code "ms"}
     */
    public String getScoreUnit() {
        return scoreUnit;
    }

    /**
     * @return elapsed game time in milliseconds
     */
    public long getDuration() {
        return duration;
    }

    /**
     * @return the date and time when the game was played
     */
    public LocalDateTime getDatePlayed() {
        return datePlayed;
    }
}
