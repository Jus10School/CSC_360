package com.justinhollis;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Measures the time between a visual prompt and the player's Enter response.
 *
 * <p>The score is expressed in milliseconds. A lower score is better.</p>
 */
public class ReactionTimeGame implements BrainGame {
    private long reactionTime;
    private long startedAt;
    private boolean complete;

    /**
     * {@inheritDoc}
     *
     * @return {@code "Reaction Time"}
     */
    @Override
    public String getGameName() {
        return "Reaction Time";
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalStateException if the game was already started or completed,
     *         or if waiting for the prompt is interrupted
     */
    @Override
    public void startGame() {
        if (startedAt != 0L || complete) {
            throw new IllegalStateException("This game has already been started.");
        }
        System.out.println("Wait for the signal...");
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(1500L, 3501L));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Reaction game was interrupted.", exception);
        }
        startedAt = System.nanoTime();
        System.out.println("Press Enter now!");
    }

    /**
     * Records the player's response and completes the game.
     *
     * @throws IllegalStateException if no prompt is waiting or a response was
     *         already recorded
     */
    public void recordResponse() {
        if (startedAt == 0L || complete) {
            throw new IllegalStateException("The game is not waiting for a response.");
        }
        reactionTime = (System.nanoTime() - startedAt) / 1_000_000L;
        complete = true;
    }

    /**
     * {@inheritDoc}
     *
     * @return {@code true} after a response is recorded
     */
    @Override
    public boolean isGameComplete() {
        return complete;
    }

    /**
     * {@inheritDoc}
     *
     * @return a result whose score and duration are in milliseconds
     * @throws IllegalStateException if no response has been recorded
     */
    @Override
    public GameResult getResult() {
        if (!complete) {
            throw new IllegalStateException("The game is not complete.");
        }
        return new GameResult(getGameName(), reactionTime, "ms", reactionTime);
    }
}
