package com.justinhollis;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Presents progressively longer strings of letters for the player to memorize.
 *
 * <p>The first round contains one letter. Each successful round adds one
 * letter, and the score is the number of completed rounds.</p>
 */
public class LetterMemoryGame implements BrainGame {
    private String letters;
    private int level = 1;
    private long startedAt;
    private boolean complete;

    /**
     * {@inheritDoc}
     *
     * @return {@code "Letter Memory"}
     */
    @Override
    public String getGameName() {
        return "Letter Memory";
    }

    /**
     * Starts or advances a round and displays the letters to memorize.
     *
     * @throws IllegalStateException if an answer is still pending, the game is
     *         complete, or the display wait is interrupted
     */
    @Override
    public void startGame() {
        if (complete || letters != null) {
            throw new IllegalStateException("Answer the current round before starting another.");
        }

        StringBuilder sequence = new StringBuilder(level);
        for (int i = 0; i < level; i++) {
            sequence.append((char) ('A' + ThreadLocalRandom.current().nextInt(26)));
        }
        letters = sequence.toString();
        if (startedAt == 0L) {
            startedAt = System.nanoTime();
        }

        System.out.println("Memorize this string: " + letters);
        try {
            Thread.sleep(2500L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Letter memory game was interrupted.", exception);
        }
        System.out.println("\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n");
        System.out.print("Enter the string: ");
    }

    /**
     * Checks the player's answer for the current round.
     *
     * @param answer string entered by the player
     * @return {@code true} for a correct answer; {@code false} otherwise
     * @throws IllegalArgumentException if {@code answer} is {@code null}
     * @throws IllegalStateException if no round is awaiting an answer
     */
    public boolean checkAnswer(String answer) {
        if (letters == null || complete) {
            throw new IllegalStateException("The game is not accepting an answer.");
        }
        if (answer == null) {
            throw new IllegalArgumentException("Answer cannot be null.");
        }

        if (letters.equals(answer.trim())) {
            level++;
            letters = null;
            return true;
        }

        complete = true;
        return false;
    }

    /**
     * {@inheritDoc}
     *
     * @return {@code true} after an incorrect answer ends the game
     */
    @Override
    public boolean isGameComplete() {
        return complete;
    }

    /**
     * {@inheritDoc}
     *
     * @return a result containing the number of completed rounds as points
     * @throws IllegalStateException if the game is not complete
     */
    @Override
    public GameResult getResult() {
        if (!complete) {
            throw new IllegalStateException("The game is not complete.");
        }
        return new GameResult(getGameName(), level - 1, "points", elapsedMillis());
    }

    private long elapsedMillis() {
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }
}
