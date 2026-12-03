package com.justinhollis;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates the active game and maintains the in-memory game history.
 *
 * <p>At most one game can be active at a time. Ending a completed game saves
 * its result through the configured repository and adds it to the history.</p>
 */
public class GameManager {
    private BrainGame currentGame;
    private final List<GameResult> gameHistory;
    private final ResultRepository resultRepository;

    /**
     * Creates a game manager backed by the supplied result repository.
     *
     * @param resultRepository repository used to load and save game results
     * @throws IllegalArgumentException if {@code resultRepository} is {@code null}
     */
    public GameManager(ResultRepository resultRepository) {
        if (resultRepository == null) {
            throw new IllegalArgumentException("Result repository cannot be null.");
        }
        this.resultRepository = resultRepository;
        this.gameHistory = new ArrayList<>(resultRepository.getAllResults());
    }

    /**
     * Starts a game as the manager's active game.
     *
     * @param game game to start
     * @throws IllegalArgumentException if {@code game} is {@code null}
     * @throws IllegalStateException if another game is active
     */
    public void startGame(BrainGame game) {
        if (game == null) {
            throw new IllegalArgumentException("Game cannot be null.");
        }
        if (currentGame != null) {
            throw new IllegalStateException("The current game must end before another game starts.");
        }
        currentGame = game;
        try {
            currentGame.startGame();
        } catch (RuntimeException exception) {
            currentGame = null;
            throw exception;
        }
    }

    /**
     * Ends the active game and persists its result.
     *
     * @throws IllegalStateException if there is no active game or it is incomplete
     */
    public void endGame() {
        if (currentGame == null) {
            throw new IllegalStateException("There is no active game.");
        }
        if (!currentGame.isGameComplete()) {
            throw new IllegalStateException("The current game is not complete.");
        }
        GameResult result = currentGame.getResult();
        resultRepository.saveResult(result);
        gameHistory.add(result);
        currentGame = null;
    }

    /**
     * Cancels the active game without saving a result.
     *
     * @throws IllegalStateException if there is no active game
     */
    public void cancelGame() {
        if (currentGame == null) {
            throw new IllegalStateException("There is no active game.");
        }
        currentGame = null;
    }

    /**
     * Gets a copy of the result history.
     *
     * @return a new list containing all loaded and newly saved results
     */
    public List<GameResult> getGameHistory() {
        return new ArrayList<>(gameHistory);
    }
}
