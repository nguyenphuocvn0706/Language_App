package com.example.language_app.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits plain text into tappable English words while keeping character offsets and
 * the containing sentence. Pure Java so it can be unit tested without Android.
 */
public final class WordTokenizer {

    /**
     * Letters with optional internal apostrophes or hyphens, e.g. "don't",
     * "well-known", "O'Brien".
     */
    private static final Pattern WORD_PATTERN =
            Pattern.compile("[\\p{L}\\p{M}]+(?:['\u2019-][\\p{L}\\p{M}]+)*");

    public static final class Word {
        private final String text;
        private final int start;
        private final int end;
        private final String source;
        private final int sentenceStart;
        private final int sentenceEnd;

        private Word(String text, int start, int end, String source, int sentenceStart,
                     int sentenceEnd) {
            this.text = text;
            this.start = start;
            this.end = end;
            this.source = source;
            this.sentenceStart = sentenceStart;
            this.sentenceEnd = sentenceEnd;
        }

        public String getText() {
            return text;
        }

        public int getStart() {
            return start;
        }

        public int getEnd() {
            return end;
        }

        /** Document offset where the containing sentence starts. */
        public int getSentenceStart() {
            return sentenceStart;
        }

        /** Document offset just past the containing sentence. */
        public int getSentenceEnd() {
            return sentenceEnd;
        }

        /**
         * Built on demand: storing the whole sentence on every word would duplicate a
         * lot of memory on long single-paragraph texts.
         */
        public String getSentence() {
            if (sentenceStart < 0 || sentenceEnd <= sentenceStart) {
                return "";
            }
            return source.substring(sentenceStart, sentenceEnd);
        }
    }

    private WordTokenizer() {
    }

    public static List<Word> tokenize(String text) {
        List<Word> words = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return words;
        }

        List<int[]> sentences = sentenceRanges(text);
        int sentenceIndex = 0;

        Matcher matcher = WORD_PATTERN.matcher(text);
        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();

            while (sentenceIndex < sentences.size() && sentences.get(sentenceIndex)[1] <= start) {
                sentenceIndex++;
            }
            int sentenceStart = -1;
            int sentenceEnd = -1;
            if (sentenceIndex < sentences.size() && sentences.get(sentenceIndex)[0] <= start) {
                int[] range = sentences.get(sentenceIndex);
                sentenceStart = range[0];
                sentenceEnd = range[1];
            }
            words.add(new Word(matcher.group(), start, end, text, sentenceStart, sentenceEnd));
        }
        return words;
    }

    /**
     * Returns the word containing the given character offset, or {@code null}.
     */
    public static Word findWordAt(List<Word> words, int offset) {
        int low = 0;
        int high = words.size() - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            Word word = words.get(mid);
            if (offset < word.start) {
                high = mid - 1;
            } else if (offset >= word.end) {
                low = mid + 1;
            } else {
                return word;
            }
        }
        return null;
    }

    private static List<int[]> sentenceRanges(String text) {
        List<int[]> ranges = new ArrayList<>();
        int length = text.length();
        int start = 0;
        int index = 0;

        while (index < length) {
            char c = text.charAt(index);

            if (c == '\n' || c == '\r') {
                addRange(ranges, text, start, index);
                int next = index + 1;
                while (next < length && (text.charAt(next) == '\n' || text.charAt(next) == '\r')) {
                    next++;
                }
                start = next;
                index = next;
                continue;
            }

            if (c == '.' || c == '!' || c == '?') {
                int next = index + 1;
                while (next < length) {
                    char punctuation = text.charAt(next);
                    if (punctuation != '.' && punctuation != '!' && punctuation != '?') {
                        break;
                    }
                    next++;
                }
                if (next >= length || Character.isWhitespace(text.charAt(next))) {
                    addRange(ranges, text, start, next);
                    start = next;
                }
                index = next;
                continue;
            }

            index++;
        }

        addRange(ranges, text, start, length);
        return ranges;
    }

    private static void addRange(List<int[]> ranges, String text, int start, int end) {
        while (start < end && Character.isWhitespace(text.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        if (end > start) {
            ranges.add(new int[]{start, end});
        }
    }
}
