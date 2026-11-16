package com.example.language_app.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the word sheet needs for one tapped word.
 */
public class WordInsight {

    public final String word;
    public final String sentence;

    public String phonetic = "";
    public String translatedWord = "";
    public String translatedMeaning = "";
    public String translatedExample = "";
    public String translatedSentence = "";

    public boolean dictionaryFound;
    public boolean dictionaryUnavailable;
    public boolean translationFailed;

    public final List<DictionaryClient.Sense> senses = new ArrayList<>();

    public WordInsight(String word, String sentence) {
        this.word = word == null ? "" : word;
        this.sentence = sentence == null ? "" : sentence;
    }

    public String primaryDefinition() {
        return senses.isEmpty() ? "" : senses.get(0).definition;
    }

    public String primaryExample() {
        for (DictionaryClient.Sense sense : senses) {
            if (sense.example != null && !sense.example.isEmpty()) {
                return sense.example;
            }
        }
        return "";
    }

    public String primaryPartOfSpeech() {
        return senses.isEmpty() ? "" : senses.get(0).partOfSpeech;
    }
}
