package com.example.language_app.utils;

import android.content.Context;
import android.util.LruCache;

import java.util.List;

/**
 * Combines a dictionary lookup with ML Kit translation. Results are cached by
 * lowercase word, which is fast and predictable for a prototype even though the
 * same word can have different senses in different sentences.
 */
public final class WordInsightRepository {

    public interface Listener {
        void onStatus(String message);

        void onResult(WordInsight insight);

        void onError(Exception error);
    }

    private final DictionaryClient dictionary = new DictionaryClient();
    private final TranslationHelper translationHelper;
    private final LruCache<String, WordInsight> cache;

    public WordInsightRepository(Context context) {
        translationHelper = new TranslationHelper(context);
        cache = new LruCache<>(100);
    }

    public void load(String rawWord, String sentence, Listener listener) {
        String key = LemmaUtils.normalize(rawWord);
        WordInsight cached = cache.get(key);
        if (cached != null) {
            listener.onResult(cached);
            return;
        }

        listener.onStatus("Looking up \"" + rawWord + "\"…");
        List<String> candidates = LemmaUtils.lemmaCandidates(rawWord);
        lookup(rawWord, sentence, candidates, 0, listener);
    }

    private void lookup(String rawWord, String sentence, List<String> candidates, int index,
                        Listener listener) {
        dictionary.lookup(candidates.get(index), new DictionaryClient.Callback() {
            @Override
            public void onResult(DictionaryClient.Entry entry) {
                build(rawWord, sentence, entry, false, listener);
            }

            @Override
            public void onNotFound() {
                if (index + 1 < candidates.size()) {
                    lookup(rawWord, sentence, candidates, index + 1, listener);
                } else {
                    build(rawWord, sentence, null, false, listener);
                }
            }

            @Override
            public void onError(Exception error) {
                build(rawWord, sentence, null, true, listener);
            }
        });
    }

    private void build(String rawWord, String sentence, DictionaryClient.Entry entry,
                      boolean dictionaryUnavailable, Listener listener) {
        WordInsight insight = new WordInsight(rawWord, sentence);
        insight.dictionaryUnavailable = dictionaryUnavailable;
        if (entry != null) {
            insight.dictionaryFound = true;
            insight.phonetic = entry.phonetic;
            insight.senses.addAll(entry.senses);
        }

        listener.onStatus("Translating…");
        translateFields(insight, 0, listener);
    }

    private void translateFields(WordInsight insight, int step, Listener listener) {
        String text;
        switch (step) {
            case 0:
                text = insight.word;
                break;
            case 1:
                text = insight.primaryDefinition();
                break;
            case 2:
                text = insight.primaryExample();
                break;
            case 3:
                text = insight.sentence;
                break;
            default:
                finish(insight, listener);
                return;
        }

        if (text.isEmpty()) {
            translateFields(insight, step + 1, listener);
            return;
        }

        translationHelper.translate(text, new TranslationHelper.Callback() {
            @Override
            public void onDownloadingModel() {
                listener.onStatus("Downloading the Vietnamese translation model…");
            }

            @Override
            public void onSuccess(String translated) {
                switch (step) {
                    case 0:
                        insight.translatedWord = translated;
                        break;
                    case 1:
                        insight.translatedMeaning = translated;
                        break;
                    case 2:
                        insight.translatedExample = translated;
                        break;
                    case 3:
                        insight.translatedSentence = translated;
                        break;
                    default:
                        break;
                }
                translateFields(insight, step + 1, listener);
            }

            @Override
            public void onError(String message, boolean modelMissing) {
                if (step == 0) {
                    // Without the word translation the rest is not worth waiting for,
                    // especially when the model download itself failed.
                    insight.translationFailed = true;
                    finish(insight, listener);
                    return;
                }
                translateFields(insight, step + 1, listener);
            }
        });
    }

    private void finish(WordInsight insight, Listener listener) {
        cache.put(LemmaUtils.normalize(insight.word), insight);
        listener.onResult(insight);
    }

    /** Giải phóng model dịch khi sheet đóng. */
    public void close() {
        translationHelper.close();
    }
}
