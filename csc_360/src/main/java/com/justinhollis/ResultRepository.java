package com.justinhollis;

import java.util.List;

/**
 * Storage contract for saving and retrieving game results.
 */
public interface ResultRepository {
    /**
     * Saves a game result.
     *
     * @param result result to save
     */
    void saveResult(GameResult result);

    /**
     * Gets every stored game result.
     *
     * @return stored results, or an empty list if none exist
     */
    List<GameResult> getAllResults();
}
