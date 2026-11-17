package com.example.language_app.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Combines a dictionary lookup with ML Kit translation. Results are cached by word
 * plus sentence, because the same word can mean different things in different
 * passages.
 */
public final class WordInsightRepository {

    public interface Listener {
        void onStatus(String message);

        void onResult(WordInsight insight);

        void onError(Exception error);
    }

    /** Không để việc chọn nghĩa bằng AI làm chậm/treo tra từ khi mạng kém. */
    private static final long SENSE_TIMEOUT_MS = 5_000L;
    private static final String TAG = "WordInsightRepository";

    private final DictionaryClient dictionary = new DictionaryClient();
    private final TranslationHelper translationHelper;
    private final LruCache<String, WordInsight> cache;

    public WordInsightRepository(Context context) {
        translationHelper = new TranslationHelper(context);
        cache = new LruCache<>(100);
    }

    public void load(String rawWord, String sentence, Listener listener) {
        String key = cacheKey(rawWord, sentence);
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

        chooseSense(insight, listener);
    }

    /**
     * Từ đa nghĩa (ví dụ "school": trường học / đàn cá) phải chọn đúng nghĩa
     * theo câu đang đọc. Gemini trả về chỉ số định nghĩa phù hợp; nếu không có
     * mạng, key hoặc quá 5 giây thì dùng nghĩa đầu tiên như trước.
     */
    private void chooseSense(WordInsight insight, Listener listener) {
        if (insight.senses.size() < 2 || insight.sentence.isEmpty()
                || !LlmClient.isConfigured()) {
            listener.onStatus("Translating…");
            translateFields(insight, 0, listener);
            return;
        }

        List<String> definitions = new ArrayList<>();
        for (DictionaryClient.Sense sense : insight.senses) {
            StringBuilder line = new StringBuilder(sense.definition);
            if (sense.example != null && !sense.example.isEmpty()) {
                line.append(" | Example: ").append(sense.example);
            }
            definitions.add(line.toString());
        }

        listener.onStatus("Choosing the right meaning…");
        Handler handler = new Handler(Looper.getMainLooper());
        boolean[] settled = {false};

        Runnable fallback = () -> {
            if (settled[0]) {
                return;
            }
            settled[0] = true;
            Log.w(TAG, "Sense selection timed out for " + insight.word);
            listener.onStatus("Translating…");
            translateFields(insight, 0, listener);
        };
        handler.postDelayed(fallback, SENSE_TIMEOUT_MS);

        LlmClient.get().selectSense(insight.word, insight.sentence, definitions,
                new LlmClient.SenseCallback() {
                    @Override
                    public void onSuccess(int index, String translationVi, String exampleVi) {
                        if (settled[0]) {
                            return;
                        }
                        settled[0] = true;
                        handler.removeCallbacks(fallback);
                        DictionaryClient.Sense chosen = insight.senses.remove(index);
                        insight.senses.add(0, chosen);
                        // Gemini đã dịch từ theo đúng nghĩa trong câu, nên không
                        // để ML Kit dịch lại từ đứng một mình (school → trường học).
                        if (translationVi != null && !translationVi.isEmpty()) {
                            insight.translatedWord = translationVi;
                        }
                        // Ví dụ của nghĩa vừa chọn cũng phải dùng nghĩa đó, tránh
                        // "school of mackerel" thành "ngôi trường của cá thu".
                        if (exampleVi != null && !exampleVi.isEmpty()
                                && chosen.example != null && !chosen.example.isEmpty()) {
                            insight.translatedExample = exampleVi;
                        }
                        listener.onStatus("Translating…");
                        translateFields(insight, 0, listener);
                    }

                    @Override
                    public void onError(String message) {
                        if (settled[0]) {
                            return;
                        }
                        settled[0] = true;
                        handler.removeCallbacks(fallback);
                        Log.w(TAG, "Sense selection failed for " + insight.word + ": " + message);
                        listener.onStatus("Translating…");
                        translateFields(insight, 0, listener);
                    }
                });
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

        // Nghĩa của từ đã được Gemini dịch theo ngữ cảnh; bỏ qua bước dịch từ đơn.
        if (step == 0 && !insight.translatedWord.isEmpty()) {
            translateFields(insight, step + 1, listener);
            return;
        }

        // Ví dụ của nghĩa đã được Gemini dịch cùng lúc.
        if (step == 2 && !insight.translatedExample.isEmpty()) {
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
        cache.put(cacheKey(insight.word, insight.sentence), insight);
        listener.onResult(insight);
    }

    /** Dịch một đoạn ngắn, dùng để sửa bản dịch câu khi đã biết nghĩa của cụm. */
    public void translateText(String text, TranslationHelper.Callback callback) {
        translationHelper.translate(text, callback);
    }

    /** Cùng một từ ở câu khác nhau có thể mang nghĩa khác, nên khoá cache gồm cả câu. */
    private static String cacheKey(String word, String sentence) {
        String context = sentence == null ? "" : sentence.trim().toLowerCase(Locale.ROOT);
        return LemmaUtils.normalize(word) + "|" + context;
    }

    /** Giải phóng model dịch khi sheet đóng. */
    public void close() {
        translationHelper.close();
    }
}
