package com.justinhollis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameManagerAndStatisticsTest {
    @Test
    void managerLoadsHistoryStartsAndEndsGame() {
        GameResult loaded = new GameResult("Number Memory", 3.0, "points", 500L);
        InMemoryRepository repository = new InMemoryRepository(List.of(loaded));
        GameManager manager = new GameManager(repository);
        TestGame game = new TestGame();

        manager.startGame(game);
        assertThrows(IllegalStateException.class, () -> manager.startGame(new TestGame()));
        assertThrows(IllegalStateException.class, manager::endGame);
        assertEquals(1, manager.getGameHistory().size());
        assertEquals(1, repository.results.size());

        manager.cancelGame();
        assertThrows(IllegalStateException.class, manager::cancelGame);
        manager.startGame(game);
        game.complete = true;
        manager.endGame();

        List<GameResult> history = manager.getGameHistory();
        assertEquals(2, history.size());
        assertEquals("Number Memory", history.get(0).getGameName());
        assertEquals(3.0, history.get(0).getScore());
        assertEquals("Test", history.get(1).getGameName());
        assertEquals(1.0, history.get(1).getScore());
        assertEquals(2, repository.results.size());

        List<GameResult> copy = history;
        copy.clear();
        assertEquals(2, manager.getGameHistory().size());
    }

    @Test
    void managerValidatesArgumentsAndState() {
        InMemoryRepository repository = new InMemoryRepository();
        GameManager manager = new GameManager(repository);

        assertThrows(IllegalArgumentException.class, () -> new GameManager(null));
        assertThrows(IllegalArgumentException.class, () -> manager.startGame(null));
        assertThrows(IllegalStateException.class, manager::endGame);

        TestGame game = new TestGame();
        manager.startGame(game);
        assertThrows(IllegalStateException.class, () -> manager.startGame(new TestGame()));
        assertThrows(IllegalStateException.class, manager::endGame);
    }

    @Test
    void statisticsCalculateAverageBestAndTotal() {
        List<GameResult> results = List.of(
                new GameResult("Reaction Time", 300.0, "ms", 300L),
                new GameResult("Reaction Time", 200.0, "ms", 200L),
                new GameResult("Number Memory", 5.0, "points", 1000L),
                new GameResult("Number Memory", 8.0, "points", 1200L));
        StatisticsService statistics =
                new StatisticsService(new InMemoryRepository(results));

        assertEquals(250.0, statistics.calculateAverageScore("Reaction Time"));
        assertEquals(6.5, statistics.calculateAverageScore("Number Memory"));
        assertEquals(0.0, statistics.calculateAverageScore("Missing"));
        assertEquals(2, statistics.getGamesPlayed("Reaction Time"));
        assertEquals(2, statistics.getGamesPlayed("Number Memory"));
        assertEquals(0, statistics.getGamesPlayed("Missing"));
        assertEquals(200.0, statistics.getPersonalBest("Reaction Time").getScore());
        assertEquals(8.0, statistics.getPersonalBest("Number Memory").getScore());
        assertNull(statistics.getPersonalBest("Missing"));
        assertEquals(4, statistics.getTotalGamesPlayed());
        assertThrows(IllegalArgumentException.class, () -> new StatisticsService(null));
    }

    @Test
    void progressStatisticsReflectResultsAddedAfterServiceCreation() {
        InMemoryRepository repository = new InMemoryRepository(
                List.of(new GameResult("Number Memory", 2.0, "points", 800L)));
        StatisticsService statistics = new StatisticsService(repository);

        assertEquals(2.0, statistics.calculateAverageScore("Number Memory"));
        assertEquals(1, statistics.getGamesPlayed("Number Memory"));
        assertEquals(2.0, statistics.getPersonalBest("Number Memory").getScore());
        assertEquals(1, statistics.getTotalGamesPlayed());

        repository.saveResult(new GameResult("Number Memory", 6.0, "points", 1100L));
        repository.saveResult(new GameResult("Sequence Memory", 4.0, "points", 900L));

        assertEquals(4.0, statistics.calculateAverageScore("Number Memory"));
        assertEquals(2, statistics.getGamesPlayed("Number Memory"));
        assertEquals(1, statistics.getGamesPlayed("Sequence Memory"));
        assertEquals(6.0, statistics.getPersonalBest("Number Memory").getScore());
        assertEquals(4.0, statistics.getPersonalBest("Sequence Memory").getScore());
        assertEquals(3, statistics.getTotalGamesPlayed());
    }

    private static class InMemoryRepository implements ResultRepository {
        private final List<GameResult> results;

        InMemoryRepository() {
            this.results = new ArrayList<>();
        }

        InMemoryRepository(List<GameResult> initial) {
            this.results = new ArrayList<>(initial);
        }

        @Override
        public void saveResult(GameResult result) {
            results.add(result);
        }

        @Override
        public List<GameResult> getAllResults() {
            return new ArrayList<>(results);
        }
    }

    private static class TestGame implements BrainGame {
        private boolean complete;

        @Override
        public String getGameName() {
            return "Test";
        }

        @Override
        public void startGame() {
        }

        @Override
        public boolean isGameComplete() {
            return complete;
        }

        @Override
        public GameResult getResult() {
            return new GameResult("Test", 1.0, "points", 1L);
        }
    }
}
