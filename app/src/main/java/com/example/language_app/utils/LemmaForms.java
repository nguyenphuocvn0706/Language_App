package com.example.language_app.utils;

import java.util.List;

// Lemma candidates for a single word, used when matching inflected expressions.
final class LemmaForms {

    private LemmaForms() {
    }

    static List<String> of(String word) {
        List<String> candidates = LemmaUtils.lemmaCandidates(word);
        // The original form is tried first by the caller; only the alternatives matter.
        if (!candidates.isEmpty() && candidates.get(0).equals(word)) {
            candidates.remove(0);
        }
        return candidates;
    }
}
