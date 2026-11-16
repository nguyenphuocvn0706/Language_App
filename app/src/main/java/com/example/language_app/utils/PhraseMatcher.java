package com.example.language_app.utils;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Finds the idiomatic expression that contains a tapped word.
 *
 * <p>The phrase list itself comes from {@code assets/phrases.tsv}; this class only
 * does the matching, so it stays pure Java and can be unit tested on the JVM.
 *
 * <p>Only windows that contain the tapped word are considered, which keeps the work
 * tiny (at most a few hundred lookups per tap) and avoids matching an idiom somewhere
 * else in the sentence.
 */
public final class PhraseMatcher {

    /** Longest expression in the bundled list. */
    public static final int MAX_TOKENS = 12;

    public static final class Match {
        private final String text;
        private final int start;
        private final int end;
        private final String normalized;

        Match(String text, int start, int end, String normalized) {
            this.text = text;
            this.start = start;
            this.end = end;
            this.normalized = normalized;
        }

        /** The expression exactly as it appears in the sentence. */
        public String getText() {
            return text;
        }

        public int getStart() {
            return start;
        }

        public int getEnd() {
            return end;
        }

        /** The dictionary key that matched, e.g. "kick the bucket" for "kicked the bucket". */
        public String getNormalized() {
            return normalized;
        }
    }

    private PhraseMatcher() {
    }

    /**
     * @param sentence  the sentence that was tapped, as shown to the user
     * @param tapOffset offset of the tap inside {@code sentence}
     * @param phrases   normalized expressions
     * @return the longest expression covering the tap, or {@code null}
     */
    public static Match findIn(String sentence, int tapOffset, Set<String> phrases) {
        if (sentence == null || sentence.isEmpty() || phrases == null || phrases.isEmpty()) {
            return null;
        }
        List<WordTokenizer.Word> tokens = WordTokenizer.tokenize(sentence);
        int count = tokens.size();
        if (count < 2) {
            return null;
        }

        int tap = -1;
        for (int i = 0; i < count; i++) {
            WordTokenizer.Word word = tokens.get(i);
            if (tapOffset >= word.getStart() && tapOffset < word.getEnd()) {
                tap = i;
                break;
            }
        }
        if (tap < 0) {
            return null;
        }

        for (int length = Math.min(MAX_TOKENS, count); length >= 2; length--) {
            int from = Math.max(0, tap - length + 1);
            int to = Math.min(tap, count - length);
            for (int start = from; start <= to; start++) {
                int windowEnd = start + length - 1;
                int charStart = tokens.get(start).getStart();
                int charEnd = tokens.get(windowEnd).getEnd();
                String text = sentence.substring(charStart, charEnd);
                String key = matchingKey(text, phrases);
                if (key != null) {
                    return new Match(text, charStart, charEnd, key);
                }
            }
        }
        return null;
    }

    /**
     * Returns the bundled key that matches this window, trying lemma forms of the
     * first and last word so "kicked the bucket" finds "kick the bucket".
     */
    private static String matchingKey(String window, Set<String> phrases) {
        String key = normalize(window);
        if (key.isEmpty()) {
            return null;
        }
        if (phrases.contains(key)) {
            return key;
        }

        String[] words = key.split(" ");
        if (words.length == 0) {
            return null;
        }

        for (String lemma : LemmaForms.of(words[0])) {
            String candidate = replace(words, 0, lemma);
            if (phrases.contains(candidate)) {
                return candidate;
            }
        }
        if (words.length > 1) {
            for (String lemma : LemmaForms.of(words[words.length - 1])) {
                String candidate = replace(words, words.length - 1, lemma);
                if (phrases.contains(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static String replace(String[] words, int index, String value) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append(i == index ? value : words[i]);
        }
        return builder.toString();
    }

    /**
     * Lowercases and collapses every non-letter to a single space, so the window
     * "don't" and the bundled key "dont" are never confused but "well-known" matches
     * "well known".
     */
    public static String normalize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT).replace('\u2019', '\'');
        StringBuilder builder = new StringBuilder(lower.length());
        boolean pendingSpace = false;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isLetter(c) || c == '\'') {
                if (pendingSpace && builder.length() > 0) {
                    builder.append(' ');
                }
                pendingSpace = false;
                builder.append(c);
            } else {
                pendingSpace = true;
            }
        }
        return builder.toString();
    }
}
