package com.example.language_app.utils;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Offline list of English idioms, proverbs and phrasal verbs, loaded once from
 * {@code assets/phrases.tsv} (~22k expressions, 370 KB).
 *
 * <p>Loading happens on a background thread; until it finishes {@link #findIn} simply
 * returns {@code null} and the sheet falls back to the AI path.
 */
public final class PhraseIndex {

    private static final String TAG = "PhraseIndex";
    private static final String ASSET = "phrases.tsv";
    private static final int EXPECTED_SIZE = 24_000;

    private static final PhraseIndex INSTANCE = new PhraseIndex();

    public static PhraseIndex get() {
        return INSTANCE;
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "phrase-index");
        thread.setDaemon(true);
        return thread;
    });

    private volatile Set<String> phrases;
    private volatile boolean loading;

    private PhraseIndex() {
    }

    public void preload(Context context) {
        if (phrases != null || loading) {
            return;
        }
        synchronized (this) {
            if (phrases != null || loading) {
                return;
            }
            loading = true;
        }

        Context appContext = context.getApplicationContext();
        executor.execute(() -> {
            Set<String> loaded = new HashSet<>(EXPECTED_SIZE);
            try (InputStream stream = appContext.getAssets().open(ASSET);
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String phrase = line.trim();
                    if (!phrase.isEmpty()) {
                        loaded.add(phrase);
                    }
                }
            } catch (IOException error) {
                Log.w(TAG, "Could not load " + ASSET + "; falling back to AI only", error);
            }
            phrases = loaded;
            loading = false;
        });
    }

    public boolean isReady() {
        Set<String> current = phrases;
        return current != null && !current.isEmpty();
    }

    public int size() {
        Set<String> current = phrases;
        return current == null ? 0 : current.size();
    }

    /**
     * Finds the expression covering {@code tapOffset}, or {@code null} when the index is
     * still loading or nothing matches.
     */
    public PhraseMatcher.Match findIn(String sentence, int tapOffset) {
        Set<String> current = phrases;
        if (current == null || current.isEmpty()) {
            return null;
        }
        return PhraseMatcher.findIn(sentence, tapOffset, current);
    }
}
