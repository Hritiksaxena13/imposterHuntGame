package com.game.imposterhunt.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class WordServiceTest {

    @Test
    void loadWords_loadsWordsCategoriesAndSubtleHints() throws IOException {
        WordService wordService = new WordService();
        wordService.loadWords();

        assertTrue(wordService.getWordCount() >= 90);
        String word = wordService.getRandomWord();
        assertNotNull(word);
        assertFalse(word.isBlank());

        String category = wordService.getCategory(word);
        assertNotNull(category);
        assertFalse(category.isBlank());
        assertNotEquals("General", category);

        String hint = wordService.getHint(word);
        assertNotNull(hint);
        assertFalse(hint.isBlank());
    }
}
