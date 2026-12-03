package com.justinhollis;

import java.util.List;

/**
 * Calculates aggregate statistics from a {@link ResultRepository}.
 */
public class StatisticsService {
    private final ResultRepository resultRepository;

    /**
     * Creates a statistics service backed by the supplied repository.
     *
     * @param resultRepository repository containing game results
     * @throws IllegalArgumentException if {@code resultRepository} is {@code null}
     */
    public StatisticsService(ResultRepository resultRepository) {
        if (resultRepository == null) {
            throw new IllegalArgumentException("Result repository cannot be null.");
        }
        this.resultRepository = resultRepository;
    }

    /**
     * Calculates the arithmetic mean score for a named game.
     *
     * @param gameName game name to include
     * @return mean score, or {@code 0.0} when no matching results exist
     */
    public double calculateAverageScore(String gameName) {
        List<GameResult> results = resultRepository.getAllResults();
        double total = 0.0;
        int count = 0;
        for (GameResult result : results) {
            if (result.getGameName().equals(gameName)) {
                total += result.getScore();
                count++;
            }
        }
        return count == 0 ? 0.0 : total / count;
    }

    /**
     * Counts saved results for a named game.
     *
     * @param gameName game name to count
     * @return the number of matching results
     */
    public int getGamesPlayed(String gameName) {
        int count = 0;
        for (GameResult result : resultRepository.getAllResults()) {
            if (result.getGameName().equals(gameName)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Gets the highest score, or the lowest score for Reaction Time.
     *
     * <p>Reaction Time scores are lower-is-better; all other games are
     * treated as higher-is-better.</p>
     *
     * @param gameName game name to include
     * @return the personal-best result, or {@code null} if none exists
     */
    public GameResult getPersonalBest(String gameName) {
        GameResult best = null;
        for (GameResult result : resultRepository.getAllResults()) {
            if (!result.getGameName().equals(gameName)) {
                continue;
            }
            boolean lowerIsBetter = "Reaction Time".equals(gameName);
            if (best == null || (lowerIsBetter
                    ? result.getScore() < best.getScore()
                    : result.getScore() > best.getScore())) {
                best = result;
            }
        }
        return best;
    }

    /**
     * Counts all stored game results.
     *
     * @return total number of completed games
     */
    public int getTotalGamesPlayed() {
        return resultRepository.getAllResults().size();
    }
}
