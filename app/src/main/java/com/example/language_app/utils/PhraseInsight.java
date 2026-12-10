package com.example.language_app.utils;

/**
 * A multi-word expression explained for a Vietnamese learner.
 */
public final class PhraseInsight {

    /** The expression as it appears in the sentence, e.g. "a white lie". */
    public final String phrase;
    /** idiom, proverb, phrasal_verb, collocation or compound. */
    public final String type;
    public final String literalVi;
    public final String meaningVi;
    public final String explanationVi;
    public final String exampleEn;
    public final String exampleVi;

    public PhraseInsight(String phrase, String type, String literalVi, String meaningVi,
                         String explanationVi, String exampleEn, String exampleVi) {
        this.phrase = phrase;
        this.type = type;
        this.literalVi = literalVi;
        this.meaningVi = meaningVi;
        this.explanationVi = explanationVi;
        this.exampleEn = exampleEn;
        this.exampleVi = exampleVi;
    }

    /** Reads the JSON produced by {@link LlmClient#analyzePhrase}. */
    static PhraseInsight fromJson(org.json.JSONObject json) {
        if (!json.optBoolean("is_multiword_expression", false)
                || !json.optBoolean("used_in_meaning", true)) {
            return null;
        }
        String phrase = json.optString("phrase", "").trim();
        String meaning = json.optString("meaning_vi", "").trim();
        if (phrase.isEmpty() || meaning.isEmpty()) {
            return null;
        }
        return new PhraseInsight(
                phrase,
                json.optString("expression_type", "").trim(),
                json.optString("literal_vi", "").trim(),
                meaning,
                json.optString("explanation_vi", "").trim(),
                json.optString("example_en", "").trim(),
                json.optString("example_vi", "").trim());
    }
}
