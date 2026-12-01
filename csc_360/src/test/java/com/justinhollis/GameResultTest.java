package com.justinhollis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class GameResultTest {
    @Test
    void storesAndExposesResultValues() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 1, 16, 30);
        GameResult result = new GameResult("Number Memory", 4.0, "points", 1200L, date);

        assertEquals("Number Memory", result.getGameName());
        assertEquals(4.0, result.getScore());
        assertEquals("points", result.getScoreUnit());
        assertEquals(1200L, result.getDuration());
        assertEquals(date, result.getDatePlayed());
    }

    @Test
    void rejectsInvalidResultValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult("", 1.0, "points", 1L));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult("Game", 1.0, "", 1L));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult("Game", Double.NaN, "points", 1L));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult("Game", 1.0, "points", -1L));
    }
}
