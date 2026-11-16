package com.example.language_app.utils;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Free English dictionary lookups from dictionaryapi.dev. No API key required.
 */
public final class DictionaryClient {

    public interface Callback {
        void onResult(Entry entry);

        void onNotFound();

        void onError(Exception error);
    }

    public static final class Sense {
        public final String partOfSpeech;
        public final String definition;
        public final String example;

        Sense(String partOfSpeech, String definition, String example) {
            this.partOfSpeech = partOfSpeech;
            this.definition = definition;
            this.example = example;
        }
    }

    public static final class Entry {
        public final String word;
        public final String phonetic;
        public final List<Sense> senses;

        Entry(String word, String phonetic, List<Sense> senses) {
            this.word = word;
            this.phonetic = phonetic;
            this.senses = senses;
        }
    }

    private static final int MAX_SENSES = 6;

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void lookup(String word, Callback callback) {
        String url = "https://api.dictionaryapi.dev/api/v2/entries/en/" + Uri.encode(word);
        Request request = new Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build();

        http.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException error) {
                mainHandler.post(() -> callback.onError(error));
            }

            @Override
            public void onResponse(Call call, Response response) {
                ResponseBody body = response.body();
                String payload = "";
                try {
                    payload = body != null ? body.string() : "";
                } catch (IOException error) {
                    mainHandler.post(() -> callback.onError(error));
                    return;
                }

                if (response.code() == 404) {
                    mainHandler.post(callback::onNotFound);
                    return;
                }
                if (!response.isSuccessful()) {
                    IOException error = new IOException("Dictionary HTTP " + response.code());
                    mainHandler.post(() -> callback.onError(error));
                    return;
                }

                Entry entry;
                try {
                    entry = parse(payload);
                } catch (JSONException error) {
                    mainHandler.post(() -> callback.onError(error));
                    return;
                }

                if (entry == null || entry.senses.isEmpty()) {
                    mainHandler.post(callback::onNotFound);
                } else {
                    mainHandler.post(() -> callback.onResult(entry));
                }
            }
        });
    }

    private Entry parse(String payload) throws JSONException {
        JSONArray entries = new JSONArray(payload);
        if (entries.length() == 0) {
            return null;
        }

        String word = "";
        String phonetic = "";
        List<Sense> senses = new ArrayList<>();

        for (int i = 0; i < entries.length() && senses.size() < MAX_SENSES; i++) {
            JSONObject entry = entries.optJSONObject(i);
            if (entry == null) {
                continue;
            }
            if (word.isEmpty()) {
                word = entry.optString("word", "");
            }
            if (phonetic.isEmpty()) {
                phonetic = firstPhonetic(entry);
            }

            JSONArray meanings = entry.optJSONArray("meanings");
            if (meanings == null) {
                continue;
            }
            for (int m = 0; m < meanings.length() && senses.size() < MAX_SENSES; m++) {
                JSONObject meaning = meanings.optJSONObject(m);
                if (meaning == null) {
                    continue;
                }
                String partOfSpeech = meaning.optString("partOfSpeech", "");
                JSONArray definitions = meaning.optJSONArray("definitions");
                if (definitions == null) {
                    continue;
                }
                for (int d = 0; d < definitions.length() && senses.size() < MAX_SENSES; d++) {
                    JSONObject definition = definitions.optJSONObject(d);
                    if (definition == null) {
                        continue;
                    }
                    String text = definition.optString("definition", "").trim();
                    if (text.isEmpty()) {
                        continue;
                    }
                    String example = definition.optString("example", "").trim();
                    senses.add(new Sense(partOfSpeech, text, example));
                }
            }
        }

        if (senses.isEmpty()) {
            return null;
        }
        return new Entry(word, phonetic, senses);
    }

    private String firstPhonetic(JSONObject entry) {
        JSONArray phonetics = entry.optJSONArray("phonetics");
        if (phonetics != null) {
            for (int i = 0; i < phonetics.length(); i++) {
                JSONObject phonetic = phonetics.optJSONObject(i);
                if (phonetic == null) {
                    continue;
                }
                String text = phonetic.optString("text", "").trim();
                if (!text.isEmpty()) {
                    return text;
                }
            }
        }
        return entry.optString("phonetic", "").trim();
    }
}
