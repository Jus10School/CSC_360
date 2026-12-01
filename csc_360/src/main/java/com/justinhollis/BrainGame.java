package com.justinhollis;

/**
 * Defines the common lifecycle and result contract for a brain-training game.
 */
public interface BrainGame {
    /**
     * Gets the display name of this game.
     *
     * @return the game's display name
     */
    String getGameName();

    /**
     * Starts or advances this game.
     *
     * @throws IllegalStateException if the game cannot be started or advanced
     */
    void startGame();

    /**
     * Reports whether the game has ended.
     *
     * @return {@code true} after a failed answer or completed reaction response;
     *         {@code false} while the game is still in progress
     */
    boolean isGameComplete();

    /**
     * Gets the result produced by this game.
     *
     * @return the completed game's result
     * @throws IllegalStateException if the game is not complete
     */
    GameResult getResult();
}
