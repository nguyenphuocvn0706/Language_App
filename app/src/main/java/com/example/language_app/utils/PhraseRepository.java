package com.example.language_app.utils;

import android.util.LruCache;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Turns a detected expression into a Vietnamese explanation with one Gemini call,
 * caching both hits and misses so repeated taps are free.
 */
public final class PhraseRepository {

    public interface Listener {
        void onPhrase(PhraseInsight insight);

        /** No expression, or it is used literally here, or AI is unavailable. */
        void onNoPhrase();

        void onError(String message);
    }

    private static final String TAG = "PhraseRepository";

    private static final PhraseRepository INSTANCE = new PhraseRepository();

    public static PhraseRepository get() {
        return INSTANCE;
    }

    private final LruCache<String, PhraseInsight> cache = new LruCache<>(60);
    private final LruCache<String, Boolean> misses = new LruCache<>(120);

    private PhraseRepository() {
    }

    /**
     * Explains an expression that the offline index already found.
     */
    public void explain(String word, String phrase, String sentence, Listener listener) {
        if (!LlmClient.isConfigured()) {
            listener.onNoPhrase();
            return;
        }
        String key = "e|" + PhraseMatcher.normalize(phrase);
        PhraseInsight cached = cache.get(key);
        if (cached != null) {
            listener.onPhrase(cached);
            return;
        }
        if (Boolean.TRUE.equals(misses.get(key))) {
            listener.onNoPhrase();
            return;
        }

        LlmClient.get().analyzePhrase(word, phrase, sentence,
                new LlmClient.JsonCallback() {
                    @Override
                    public void onSuccess(String json) {
                        PhraseInsight insight = parse(json);
                        if (insight == null) {
                            misses.put(key, Boolean.TRUE);
                            listener.onNoPhrase();
                        } else {
                            cache.put(key, insight);
                            listener.onPhrase(insight);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        Log.w(TAG, "Không phân tích được cụm từ: " + message);
                        listener.onError(message);
                    }
                });
    }

    /**
     * Asks the model whether the tapped word belongs to an expression the offline
     * index does not know about ("a white lie" is missing from the bundled list).
     */
    public void detect(String word, String sentence, Listener listener) {
        if (!LlmClient.isConfigured()) {
            listener.onNoPhrase();
            return;
        }
        String key = "d|" + PhraseMatcher.normalize(word) + "|" + sentence.hashCode();
        PhraseInsight cached = cache.get(key);
        if (cached != null) {
            listener.onPhrase(cached);
            return;
        }
        if (Boolean.TRUE.equals(misses.get(key))) {
            listener.onNoPhrase();
            return;
        }

        LlmClient.get().analyzePhrase(word, "", sentence,
                new LlmClient.JsonCallback() {
                    @Override
                    public void onSuccess(String json) {
                        PhraseInsight insight = parse(json);
                        if (insight == null) {
                            misses.put(key, Boolean.TRUE);
                            listener.onNoPhrase();
                        } else {
                            cache.put(key, insight);
                            listener.onPhrase(insight);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        Log.w(TAG, "Không phân tích được cụm từ: " + message);
                        listener.onError(message);
                    }
                });
    }

    private PhraseInsight parse(String json) {
        try {
            return PhraseInsight.fromJson(new JSONObject(json));
        } catch (JSONException error) {
            Log.w(TAG, "Could not parse the phrase response", error);
            return null;
        }
    }
}
