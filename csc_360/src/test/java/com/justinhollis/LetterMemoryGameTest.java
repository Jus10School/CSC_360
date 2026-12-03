package com.justinhollis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class LetterMemoryGameTest {
    @Test
    void growsDisplayedStringByOneLetterPerCorrectLevel() {
        LetterMemoryGame game = new LetterMemoryGame();

        String levelOne = startAndReadLetters(game);
        assertEquals(1, levelOne.length());
        assertTrue(game.checkAnswer(levelOne));

        String levelTwo = startAndReadLetters(game);
        assertEquals(2, levelTwo.length());
        assertTrue(game.checkAnswer(levelTwo.toLowerCase(Locale.ROOT)));

        String levelThree = startAndReadLetters(game);
        assertEquals(3, levelThree.length());
        assertFalse(game.checkAnswer(makeDifferentString(levelThree)));

        assertTrue(game.isGameComplete());
        assertEquals("Letter Memory", game.getResult().getGameName());
        assertEquals(2.0, game.getResult().getScore());
        assertEquals("points", game.getResult().getScoreUnit());
    }

    @Test
    void cannotAnswerOrGetResultBeforeTheGameIsReady() {
        LetterMemoryGame game = new LetterMemoryGame();

        assertEquals("Letter Memory", game.getGameName());
        assertFalse(game.isGameComplete());
        assertThrows(IllegalStateException.class, () -> game.checkAnswer("A"));
        assertThrows(IllegalStateException.class, game::getResult);
    }

    private static String startAndReadLetters(LetterMemoryGame game) {
        game.startGame();
        return game.getCurrentLetters();
    }

    private static String makeDifferentString(String letters) {
        char firstLetter = letters.charAt(0);
        char replacement = Character.isUpperCase(firstLetter)
                ? (firstLetter == 'A' ? 'B' : 'A')
                : (firstLetter == 'a' ? 'b' : 'a');
        return replacement + letters.substring(1);
    }
}
