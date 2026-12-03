package com.justinhollis;

/**
 * Measures the time between a visual prompt and the player's response.
 *
 * <p>The score is expressed in milliseconds. A lower score is better.</p>
 */
public class ReactionTimeGame implements BrainGame {
    private long reactionTime;
    private long startedAt;
    private boolean started;
    private boolean responseWindowOpen;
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
     * @throws IllegalStateException if the game was already started or completed
     */
    @Override
    public void startGame() {
        if (started || complete) {
            throw new IllegalStateException("This game has already been started.");
        }
        started = true;
    }

    /**
     * Marks the moment when the player may respond to the reaction prompt.
     *
     * @throws IllegalStateException if the game has not started, the prompt is
     *         already active, or the game is complete
     */
    public void beginResponseWindow() {
        if (!started || responseWindowOpen || complete) {
            throw new IllegalStateException("The reaction prompt cannot be started now.");
        }
        responseWindowOpen = true;
        startedAt = System.nanoTime();
    }

    /**
     * Records the player's response and completes the game.
     *
     * @throws IllegalStateException if no prompt is waiting or a response was
     *         already recorded
     */
    public void recordResponse() {
        if (!responseWindowOpen || complete) {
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
