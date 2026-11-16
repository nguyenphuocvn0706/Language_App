package com.example.language_app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.List;

public class WordTokenizerTest {

    @Test
    public void tokenizesWordsWithOffsets() {
        String text = "Hello brave world.";
        List<WordTokenizer.Word> words = WordTokenizer.tokenize(text);

        assertEquals(3, words.size());
        assertEquals("Hello", words.get(0).getText());
        assertEquals(0, words.get(0).getStart());
        assertEquals(5, words.get(0).getEnd());
        assertEquals("world", words.get(2).getText());
        assertEquals(12, words.get(2).getStart());
        assertEquals(17, words.get(2).getEnd());
    }

    @Test
    public void keepsContractionsHyphensAndApostrophes() {
        List<WordTokenizer.Word> words =
                WordTokenizer.tokenize("I don't like well-known books, O'Brien.");

        assertEquals("don't", words.get(1).getText());
        assertEquals("well-known", words.get(3).getText());
        assertEquals("O'Brien", words.get(5).getText());
    }

    @Test
    public void associatesEveryWordWithItsSentence() {
        List<WordTokenizer.Word> words =
                WordTokenizer.tokenize("First one. Second one! Third?");

        assertEquals("First one.", words.get(0).getSentence());
        assertEquals("First one.", words.get(1).getSentence());
        assertEquals("Second one!", words.get(2).getSentence());
        assertEquals("Third?", words.get(4).getSentence());
    }

    @Test
    public void handlesNewlinesAsSentenceBoundaries() {
        List<WordTokenizer.Word> words =
                WordTokenizer.tokenize("Line one\nLine two\n\nLine three");

        assertEquals("Line one", words.get(0).getSentence());
        assertEquals("Line two", words.get(2).getSentence());
        assertEquals("Line three", words.get(4).getSentence());
    }

    @Test
    public void findWordAtReturnsWordOrNull() {
        List<WordTokenizer.Word> words = WordTokenizer.tokenize("Tap a word.");

        assertNotNull(WordTokenizer.findWordAt(words, 0));
        assertEquals("word", WordTokenizer.findWordAt(words, 6).getText());
        assertNull(WordTokenizer.findWordAt(words, 3));
        assertNull(WordTokenizer.findWordAt(words, 20));
    }

    @Test
    public void ignoresPunctuationOnlyText() {
        assertEquals(0, WordTokenizer.tokenize("... !!! ???").size());
        assertEquals(0, WordTokenizer.tokenize("").size());
        assertEquals(0, WordTokenizer.tokenize(null).size());
    }
}
