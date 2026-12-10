package com.example.language_app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class PhraseMatcherTest {

    private static Set<String> index(String... phrases) {
        Set<String> set = new HashSet<>();
        for (String phrase : phrases) {
            set.add(phrase);
        }
        return set;
    }

    @Test
    public void findsExpressionContainingTheTappedWord() {
        String sentence = "He kicked the bucket last year.";
        Set<String> phrases = index("kick the bucket", "the bucket");

        PhraseMatcher.Match match = PhraseMatcher.findIn(sentence, sentence.indexOf("bucket"), phrases);

        assertNotNull(match);
        assertEquals("kicked the bucket", match.getText());
        assertEquals(3, match.getStart());
        assertEquals(20, match.getEnd());
        assertEquals("kick the bucket", match.getNormalized());
    }

    @Test
    public void prefersTheLongestExpression() {
        String sentence = "That exam was a piece of cake.";
        Set<String> phrases = index("piece of cake", "a piece of cake", "cake");

        PhraseMatcher.Match match = PhraseMatcher.findIn(sentence, sentence.indexOf("cake"), phrases);

        assertNotNull(match);
        assertEquals("a piece of cake", match.getText());
    }

    @Test
    public void matchesInflectedVerbs() {
        String sentence = "They broke the ice with a joke.";
        Set<String> phrases = index("break the ice");

        PhraseMatcher.Match match = PhraseMatcher.findIn(sentence, sentence.indexOf("ice"), phrases);

        assertNotNull(match);
        assertEquals("broke the ice", match.getText());
        assertEquals("break the ice", match.getNormalized());
    }

    @Test
    public void matchesRegularInflections() {
        String sentence = "She gave up smoking.";
        Set<String> phrases = index("give up");

        PhraseMatcher.Match match = PhraseMatcher.findIn(sentence, sentence.indexOf("gave"), phrases);

        assertNotNull(match);
        assertEquals("gave up", match.getText());
        assertEquals("give up", match.getNormalized());
    }

    @Test
    public void returnsNullForOrdinaryProse() {
        String sentence = "The old lighthouse stood at the edge of the harbor.";
        Set<String> phrases = index("break the ice", "under the weather", "piece of cake");

        assertNull(PhraseMatcher.findIn(sentence, sentence.indexOf("harbor"), phrases));
    }

    @Test
    public void ignoresExpressionsThatDoNotCoverTheTap() {
        String sentence = "She told him a white lie about his haircut.";
        Set<String> phrases = index("white lie");

        assertNotNull(PhraseMatcher.findIn(sentence, sentence.indexOf("white"), phrases));
        assertNull(PhraseMatcher.findIn(sentence, sentence.indexOf("haircut"), phrases));
    }

    @Test
    public void normalizesApostrophesAndHyphens() {
        assertEquals("don't", PhraseMatcher.normalize("Don\u2019t"));
        assertEquals("well known", PhraseMatcher.normalize("well-known"));
        assertEquals("a white lie", PhraseMatcher.normalize("  A   white   lie.  "));
        assertEquals("", PhraseMatcher.normalize(null));
    }

    @Test
    public void handlesEmptyInput() {
        assertNull(PhraseMatcher.findIn("", 0, index("break the ice")));
        assertNull(PhraseMatcher.findIn(null, 0, index("break the ice")));
        assertNull(PhraseMatcher.findIn("one", 0, index("break the ice")));
        assertNull(PhraseMatcher.findIn("break the ice", 0, index()));
    }
}
