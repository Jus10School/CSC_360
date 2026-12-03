package com.justinhollis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GameImplementationsTest {
    @Test
    void reactionTimeRecordsResultAndValidatesState() {
        ReactionTimeGame game = new ReactionTimeGame();
        assertEquals("Reaction Time", game.getGameName());
        assertFalse(game.isGameComplete());
        assertThrows(IllegalStateException.class, game::recordResponse);
        assertThrows(IllegalStateException.class, game::beginResponseWindow);
        assertThrows(IllegalStateException.class, game::getResult);

        game.startGame();
        game.beginResponseWindow();
        assertThrows(IllegalStateException.class, game::beginResponseWindow);
        game.recordResponse();

        assertTrue(game.isGameComplete());
        assertEquals("Reaction Time", game.getResult().getGameName());
        assertEquals("ms", game.getResult().getScoreUnit());
        assertThrows(IllegalStateException.class, game::startGame);
        assertThrows(IllegalStateException.class, game::recordResponse);
    }

    @Test
    void numberMemoryCompletesAfterIncorrectAnswer() {
        NumberMemoryGame game = new NumberMemoryGame();
        assertEquals("Number Memory", game.getGameName());
        assertFalse(game.isGameComplete());
        assertThrows(IllegalStateException.class, () -> game.checkAnswer("1"));
        assertThrows(IllegalStateException.class, game::getResult);

        game.startGame();
        assertEquals(3, game.getCurrentNumber().length());
        assertThrows(IllegalArgumentException.class, () -> game.checkAnswer(null));
        assertFalse(game.checkAnswer("definitely-not-the-number"));

        assertTrue(game.isGameComplete());
        assertEquals(0.0, game.getResult().getScore());
        assertEquals("points", game.getResult().getScoreUnit());
        assertThrows(IllegalStateException.class, game::startGame);
        assertThrows(IllegalStateException.class, () -> game.checkAnswer("1"));
    }

    @Test
    void sequenceMemoryCompletesAfterIncorrectAnswer() {
        SequenceMemoryGame game = new SequenceMemoryGame();
        assertEquals("Sequence Memory", game.getGameName());
        assertFalse(game.isGameComplete());
        assertThrows(IllegalStateException.class, () -> game.checkSequence(List.of(1)));
        assertThrows(IllegalStateException.class, game::getResult);

        game.startGame();
        assertEquals(3, game.getCurrentSequence().size());
        assertThrows(IllegalArgumentException.class, () -> game.checkSequence(null));
        assertFalse(game.checkSequence(List.of(-1, -2, -3)));

        assertTrue(game.isGameComplete());
        assertEquals(0.0, game.getResult().getScore());
        assertEquals("points", game.getResult().getScoreUnit());
        assertThrows(IllegalStateException.class, game::startGame);
        assertThrows(IllegalStateException.class, () -> game.checkSequence(List.of(1)));
    }
}
