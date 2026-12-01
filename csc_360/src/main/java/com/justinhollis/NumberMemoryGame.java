package com.justinhollis;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Presents progressively longer numbers for the player to memorize.
 *
 * <p>The first round contains three digits. Each successful round adds one
 * digit, and the score is the number of completed rounds.</p>
 */
public class NumberMemoryGame implements BrainGame {
    private String number;
    private int level = 1;
    private long startedAt;
    private boolean complete;
    private boolean correct;

    /**
     * Gets the fixed name used to identify this game.
     *
     * @return {@code "Number Memory"}
     */
    @Override
    public String getGameName() {
        return "Number Memory";
    }

    /**
     * Starts or advances a round and displays the number to memorize.
     *
     * @throws IllegalStateException if an answer is still pending, the game is
     *         complete, or the display wait is interrupted
     */
    @Override
    public void startGame() {
        if (complete || (number != null && !number.isEmpty())) {
            throw new IllegalStateException("Answer the current round before starting another.");
        }
        StringBuilder digits = new StringBuilder(level + 2);
        for (int i = 0; i < level + 2; i++) {
            digits.append(ThreadLocalRandom.current().nextInt(10));
        }
        number = digits.toString();
        if (startedAt == 0L) {
            startedAt = System.nanoTime();
        }
        System.out.println("Memorize this number: " + number);
        try {
            Thread.sleep(2500L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Number memory game was interrupted.", exception);
        }
        System.out.println("\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n");
        System.out.print("Enter the number: ");
    }

    /**
     * Checks the player's answer for the current round.
     *
     * @param answer answer entered by the player
     * @return {@code true} for a correct answer; {@code false} otherwise
     * @throws IllegalArgumentException if {@code answer} is {@code null}
     * @throws IllegalStateException if no round is awaiting an answer
     */
    public boolean checkAnswer(String answer) {
        if (number == null || complete) {
            throw new IllegalStateException("The game is not accepting an answer.");
        }
        if (answer == null) {
            throw new IllegalArgumentException("Answer cannot be null.");
        }
        correct = number.equals(answer.trim());
        if (correct) {
            level++;
            number = null;
        } else {
            complete = true;
        }
        return correct;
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
        long score = Math.max(0, level - 1);
        return new GameResult(getGameName(), score, "points", elapsedMillis());
    }

    private long elapsedMillis() {
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }
}
