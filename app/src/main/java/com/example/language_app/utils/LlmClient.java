package com.example.language_app.utils;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;

import com.example.language_app.BuildConfig;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Minimal Gemini REST client. The key is injected at build time from
 * local.properties (GEMINI_API_KEY).
 */
public final class LlmClient {

    public interface Callback {
        void onSuccess(String text);

        void onError(String message);
    }

    /** Callback for JSON-mode responses; {@code json} is the raw model text. */
    public interface JsonCallback {
        void onSuccess(String json);

        void onError(String message);
    }

    /** Callback for the context-aware dictionary sense picker. */
    public interface SenseCallback {
        /**
         * @param index zero-based index of the definition that fits the sentence.
         * @param translationVi short Vietnamese meaning of the word in that context;
         *                      empty when the model did not provide one.
         * @param exampleVi Vietnamese translation of the chosen definition's example;
         *                  empty when the definition has no example.
         */
        void onSuccess(int index, String translationVi, String exampleVi);

        void onError(String message);
    }

    private static final String TAG = "LlmClient";
    private static final String MODEL = "gemini-2.5-flash";
    /**
     * Used when the main model is out of free-tier quota or overloaded. It has a
     * separate daily quota and is still fast enough for these short requests.
     */
    private static final String FALLBACK_MODEL = "gemini-3.5-flash-lite";
    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String GENERATE = ":generateContent";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final int MAX_HISTORY_MESSAGES = 12;

    private static final LlmClient INSTANCE = new LlmClient();

    public static LlmClient get() {
        return INSTANCE;
    }

    public static boolean isConfigured() {
        return !TextUtils.isEmpty(BuildConfig.GEMINI_API_KEY);
    }

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build();

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private LlmClient() {
    }

    public void askAboutDocument(String document, List<ChatMessage> history, String question,
                                 Callback callback) {
        String systemInstruction =
                "You are a reading assistant inside an OCR reading app. The user is reading "
                        + "this English text:\n\n\"\"\"\n" + document + "\n\"\"\"\n\n"
                        + "Rules:\n"
                        + "- Always answer in Vietnamese unless the user explicitly asks for "
                        + "another language.\n"
                        + "- Ground your answers in the text whenever possible and quote short "
                        + "excerpts.\n"
                        + "- If the text does not contain the answer, say so clearly before "
                        + "adding general knowledge.\n"
                        + "- Keep answers concise and easy to read on a phone.\n"
                        + "- Use plain text only: no Markdown, bold markers, or tables. Simple "
                        + "line breaks and dashes are fine.\n";
        send(systemInstruction, history, question, null, callback);
    }

    public void explainWord(String word, String sentence, Callback callback) {
        String systemInstruction =
                "You are a friendly English-Vietnamese dictionary for a language learner. "
                        + "Explain the requested word as it is used in the provided sentence. "
                        + "Answer in Vietnamese. Be concise. Use plain text, no Markdown.";
        String question = "Word: " + word + "\nSentence: " + sentence
                + "\n\nGive: part of speech, Vietnamese meaning in this context, and one short "
                + "English example with a Vietnamese translation.";
        send(systemInstruction, new ArrayList<>(), question, null, callback);
    }

    /**
     * Asks Gemini to explain a multi-word expression, or to detect one around a tapped
     * word when {@code phrase} is empty. Returns JSON shaped by the response schema.
     */
    public void analyzePhrase(String word, String phrase, String sentence, JsonCallback callback) {
        JSONObject generationConfig;
        try {
            generationConfig = buildPhraseGenerationConfig();
        } catch (JSONException error) {
            callback.onError("Could not build the phrase request.");
            return;
        }

        boolean knownPhrase = phrase != null && !phrase.trim().isEmpty();
        String systemInstruction =
                "You analyse English multi-word expressions for a Vietnamese learner and "
                        + "write natural Vietnamese. Answer with JSON only, following the "
                        + "response schema. Never assemble a Vietnamese phrase word by word: "
                        + "use the equivalent a Vietnamese speaker would actually say. For "
                        + "example \"white lie\" is \"lời nói dối vô hại\", never "
                        + "\"lời nói dối trắng\" and never \"lời nói dối trắng trợn\".";

        StringBuilder prompt = new StringBuilder();
        prompt.append("The reader tapped the word \"").append(word)
                .append("\" in this sentence:\n\"").append(sentence).append("\"\n\n");
        if (knownPhrase) {
            prompt.append("The expression \"").append(phrase.trim())
                    .append("\" appears in that sentence. Explain it.\n\n");
        } else {
            prompt.append("Decide whether that word is part of a multi-word expression whose "
                            + "meaning is not the sum of its words (idiom, proverb, phrasal verb, "
                            + "fixed collocation or compound). Only report an expression that "
                            + "actually occurs in the sentence.\n\n");
        }
        prompt.append("Rules:\n")
                .append("- phrase: the expression exactly as it appears in the sentence, keeping "
                        + "articles and inflections.\n")
                .append("- expression_type: idiom, proverb, phrasal_verb, collocation, compound "
                        + "or none.\n")
                .append("- literal_vi: a straight word-for-word Vietnamese rendering of the "
                        + "words. It may sound unnatural; it exists only to show the contrast.\n")
                .append("- meaning_vi: the natural Vietnamese equivalent of the whole "
                        + "expression, phrased the way a Vietnamese speaker would say it. Do "
                        + "not translate word by word and do not list a second, opposite or "
                        + "unrelated sense.\n")
                .append("- explanation_vi: one or two short Vietnamese sentences explaining when "
                        + "the expression is used. Use the meaning from meaning_vi, not the "
                        + "literal rendering.\n")
                .append("- example_en and example_vi: one short example sentence and its "
                        + "natural Vietnamese translation. The expression must keep the meaning "
                        + "given in meaning_vi inside that translation; never translate one of "
                        + "its words literally (for \"school of fish\" write \"đàn cá\", never "
                        + "\"trường cá\" or \"trường học\").\n")
                .append("- used_in_meaning: true when the expression is used here with the "
                        + "meaning you described above; false when the words are meant literally "
                        + "(for example \"he kicked the bucket across the yard\").\n");
        if (knownPhrase) {
            prompt.append("- is_multiword_expression: true.\n");
        } else {
            prompt.append("- If the word is not part of such an expression, set "
                    + "is_multiword_expression to false and expression_type to none.\n");
        }
        prompt.append("- Phrasal verbs count as expressions even when the meaning is "
                + "figurative only in the usual sense (\"gave up smoking\").\n");

        send(systemInstruction, new ArrayList<>(), prompt.toString(), generationConfig,
                new Callback() {
                    @Override
                    public void onSuccess(String text) {
                        callback.onSuccess(text);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onError(message);
                    }
                });
    }

    /**
     * Asks Gemini which dictionary definition matches the word in the given sentence and
     * how that sense should be said in Vietnamese. Returns a zero-based index into
     * {@code definitions}; the model answers with a one-based number so the prompt stays
     * simple.
     */
    public void selectSense(String word, String sentence, List<String> definitions,
                            SenseCallback callback) {
        JSONObject generationConfig;
        try {
            generationConfig = new JSONObject()
                    .put("temperature", 0)
                    .put("maxOutputTokens", 192)
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", new JSONObject()
                            .put("type", "OBJECT")
                            .put("properties", new JSONObject()
                                    .put("index", new JSONObject().put("type", "INTEGER"))
                                    .put("translation_vi", new JSONObject().put("type", "STRING"))
                                    .put("example_vi", new JSONObject().put("type", "STRING")))
                            .put("required", new JSONArray()
                                    .put("index")
                                    .put("translation_vi")
                                    .put("example_vi")))
                    .put("thinkingConfig", new JSONObject().put("thinkingBudget", 0));
        } catch (JSONException error) {
            callback.onError("Could not build the sense request.");
            return;
        }

        String systemInstruction =
                "You are an English-Vietnamese dictionary editor. Choose the dictionary "
                        + "definition that best matches how the target word is used in the "
                        + "provided sentence. Use the sentence context, the part of speech and "
                        + "the definition wording. Answer with JSON only. The index is "
                        + "one-based and must refer to one of the numbered definitions. The "
                        + "translation_vi field is the short Vietnamese meaning of the word as "
                        + "used in this sentence, never a word-for-word gloss of another sense. "
                        + "The example_vi field translates the example of the definition you "
                        + "chose, and must use translation_vi for the target word.";

        StringBuilder prompt = new StringBuilder();
        prompt.append("Word: ").append(word).append('\n');
        prompt.append("Sentence: ").append(sentence).append("\n\nDefinitions:\n");
        for (int i = 0; i < definitions.size(); i++) {
            prompt.append(i + 1).append(". ").append(definitions.get(i)).append('\n');
        }
        prompt.append("\nReturn the number of the definition that fits the sentence best, "
                + "the Vietnamese meaning of the word in this sentence, and a Vietnamese "
                + "translation of that definition's example (empty when it has none).\n")
                .append("Examples:\n")
                .append("- In \"I study at school.\" the education definition fits and "
                        + "translation_vi is \"trường học\".\n")
                .append("- In \"We saw a school of fish.\" the group-of-fish definition fits "
                        + "and translation_vi is \"đàn\", not \"trường học\".\n")
                .append("Keep translation_vi to one to three words.");

        send(systemInstruction, new ArrayList<>(), prompt.toString(), generationConfig,
                new Callback() {
                    @Override
                    public void onSuccess(String text) {
                        try {
                            JSONObject json = new JSONObject(text);
                            int index = json.optInt("index", 0) - 1;
                            String translation = json.optString("translation_vi", "").trim();
                            String example = json.optString("example_vi", "").trim();
                            if (index < 0 || index >= definitions.size()) {
                                callback.onError("Gemini returned an invalid sense index.");
                            } else {
                                callback.onSuccess(index, translation, example);
                            }
                        } catch (JSONException error) {
                            callback.onError("Could not read the Gemini sense.");
                        }
                    }

                    @Override
                    public void onError(String message) {
                        callback.onError(message);
                    }
                });
    }

    /**
     * JSON mode with thinking disabled: thinking tokens count against
     * maxOutputTokens and truncate the object when the budget is tight.
     */
    private JSONObject buildPhraseGenerationConfig() throws JSONException {
        JSONObject properties = new JSONObject()
                .put("is_multiword_expression", new JSONObject().put("type", "BOOLEAN"))
                .put("phrase", new JSONObject().put("type", "STRING"))
                .put("expression_type", new JSONObject()
                        .put("type", "STRING")
                        .put("enum", new JSONArray()
                                .put("idiom")
                                .put("proverb")
                                .put("phrasal_verb")
                                .put("collocation")
                                .put("compound")
                                .put("none")))
                .put("literal_vi", new JSONObject().put("type", "STRING"))
                .put("meaning_vi", new JSONObject().put("type", "STRING"))
                .put("explanation_vi", new JSONObject().put("type", "STRING"))
                .put("example_en", new JSONObject().put("type", "STRING"))
                .put("example_vi", new JSONObject().put("type", "STRING"))
                .put("used_in_meaning", new JSONObject().put("type", "BOOLEAN"));

        JSONObject schema = new JSONObject()
                .put("type", "OBJECT")
                .put("properties", properties)
                .put("required", new JSONArray()
                        .put("is_multiword_expression")
                        .put("phrase")
                        .put("expression_type")
                        .put("meaning_vi")
                        .put("explanation_vi")
                        .put("used_in_meaning"));

        return new JSONObject()
                .put("temperature", 0.2)
                .put("maxOutputTokens", 1200)
                .put("responseMimeType", "application/json")
                .put("responseSchema", schema)
                .put("thinkingConfig", new JSONObject().put("thinkingBudget", 0));
    }

    /**
     * Identifies up to 6 distinct, prominent everyday objects in a JPEG image using Gemini Vision,
     * returning JSON matching the object-recognition schema (including normalized box_2d coords).
     */
    public void detectObjects(byte[] jpegBytes, JsonCallback callback) {
        if (jpegBytes == null || jpegBytes.length == 0) {
            callback.onError("No image data provided.");
            return;
        }
        JSONObject generationConfig;
        try {
            generationConfig = buildObjectDetectionGenerationConfig();
        } catch (JSONException error) {
            callback.onError("Could not build the object detection request.");
            return;
        }

        String systemInstruction =
                "You are an English vocabulary teacher for Vietnamese learners. "
                        + "Identify distinct, prominent everyday physical objects visible in the photo "
                        + "and answer with JSON only following the response schema.";

        String prompt =
                "Identify up to " + ObjectOverlayLayout.MAX_OBJECTS
                        + " distinct, most prominent everyday objects clearly visible in this photo.\n"
                        + "Rules:\n"
                        + "- word: concise natural English learner vocabulary in lowercase singular form "
                        + "(prefer single nouns like \"cup\", \"book\", \"lamp\", \"chair\", or common "
                        + "2-word nouns like \"coffee mug\", \"potted plant\", \"water bottle\" when natural).\n"
                        + "- Deduplicate repeated objects (if there are several books, report \"book\" once "
                        + "on the clearest instance).\n"
                        + "- meaning_vi: natural concise Vietnamese meaning (e.g. \"cốc\", \"chậu cây\").\n"
                        + "- phonetic: IPA pronunciation enclosed in slashes (e.g. \"/kʌp/\").\n"
                        + "- cefr: one of A1, A2, B1, B2, C1.\n"
                        + "- definition_en: one short, simple English learner definition.\n"
                        + "- example_en: one short, natural English example sentence using the word.\n"
                        + "- box_2d: tight bounding box [ymin, xmin, ymax, xmax] with integers from 0 to 1000.\n"
                        + "- If no clear everyday objects are visible, return an empty objects array.";

        String base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP);
        JSONArray userParts;
        try {
            userParts = new JSONArray()
                    .put(new JSONObject().put("inline_data", new JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", base64)))
                    .put(new JSONObject().put("text", prompt));
        } catch (JSONException error) {
            callback.onError("Could not encode the image for Gemini.");
            return;
        }

        sendWithParts(MODEL, systemInstruction, new ArrayList<>(), userParts,
                generationConfig, true, new Callback() {
                    @Override
                    public void onSuccess(String text) {
                        callback.onSuccess(text);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onError(message);
                    }
                });
    }

    private JSONObject buildObjectDetectionGenerationConfig() throws JSONException {
        JSONObject itemProperties = new JSONObject()
                .put("word", new JSONObject().put("type", "STRING"))
                .put("meaning_vi", new JSONObject().put("type", "STRING"))
                .put("phonetic", new JSONObject().put("type", "STRING"))
                .put("cefr", new JSONObject()
                        .put("type", "STRING")
                        .put("enum", new JSONArray()
                                .put("A1")
                                .put("A2")
                                .put("B1")
                                .put("B2")
                                .put("C1")))
                .put("definition_en", new JSONObject().put("type", "STRING"))
                .put("example_en", new JSONObject().put("type", "STRING"))
                .put("box_2d", new JSONObject()
                        .put("type", "ARRAY")
                        .put("items", new JSONObject().put("type", "INTEGER")));

        JSONObject itemSchema = new JSONObject()
                .put("type", "OBJECT")
                .put("properties", itemProperties)
                .put("required", new JSONArray()
                        .put("word")
                        .put("meaning_vi")
                        .put("phonetic")
                        .put("cefr")
                        .put("definition_en")
                        .put("example_en")
                        .put("box_2d"));

        JSONObject rootSchema = new JSONObject()
                .put("type", "OBJECT")
                .put("properties", new JSONObject()
                        .put("objects", new JSONObject()
                                .put("type", "ARRAY")
                                .put("items", itemSchema)))
                .put("required", new JSONArray().put("objects"));

        return new JSONObject()
                .put("temperature", 0.2)
                .put("maxOutputTokens", 1600)
                .put("responseMimeType", "application/json")
                .put("responseSchema", rootSchema)
                .put("thinkingConfig", new JSONObject().put("thinkingBudget", 0));
    }

    private void send(String systemInstruction, List<ChatMessage> history, String userText,
                      JSONObject generationConfig, Callback callback) {
        send(MODEL, systemInstruction, history, userText, generationConfig, true, callback);
    }

    private void send(String model, String systemInstruction, List<ChatMessage> history,
                      String userText, JSONObject generationConfig, boolean allowFallback,
                      Callback callback) {
        JSONArray userParts;
        try {
            userParts = new JSONArray().put(new JSONObject().put("text", userText));
        } catch (JSONException error) {
            callback.onError("Could not build the Gemini request.");
            return;
        }
        sendWithParts(model, systemInstruction, history, userParts,
                generationConfig, allowFallback, callback);
    }

    private void sendWithParts(String model, String systemInstruction, List<ChatMessage> history,
                               JSONArray userParts, JSONObject generationConfig,
                               boolean allowFallback, Callback callback) {
        if (!isConfigured()) {
            callback.onError("Gemini API key is missing. Add GEMINI_API_KEY to local.properties "
                    + "and rebuild.");
            return;
        }

        String payload;
        try {
            payload = buildPayload(systemInstruction, history, userParts, generationConfig);
        } catch (JSONException error) {
            callback.onError("Could not build the Gemini request.");
            return;
        }

        Request request = new Request.Builder()
                .url(ENDPOINT + model + GENERATE)
                .header("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
                .header("Content-Type", "application/json")
                .post(RequestBody.create(payload, JSON))
                .build();

        http.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException error) {
                String message = error.getMessage() == null
                        ? "Network error."
                        : "Network error: " + error.getMessage();
                Log.w(TAG, "Request failed: " + message);
                mainHandler.post(() -> callback.onError(message));
            }

            @Override
            public void onResponse(Call call, Response response) {
                ResponseBody body = response.body();
                try {
                    String raw = body == null ? "" : body.string();
                    if (!response.isSuccessful()) {
                        int code = response.code();
                        if (allowFallback && isRetryable(code)) {
                            // Quota is per model, and the fallback model does not accept
                            // thinkingConfig, so drop it for that request.
                            Log.w(TAG, model + " returned " + code + "; retrying with "
                                    + FALLBACK_MODEL);
                            JSONObject fallbackConfig = withoutThinkingConfig(generationConfig);
                            mainHandler.post(() -> sendWithParts(FALLBACK_MODEL, systemInstruction,
                                    history, userParts, fallbackConfig, false, callback));
                            return;
                        }
                        String message = errorMessage(code, raw);
                        Log.w(TAG, model + " returned " + code + ": " + message);
                        mainHandler.post(() -> callback.onError(message));
                        return;
                    }
                    String text = extractText(raw);
                    if (text.isEmpty()) {
                        mainHandler.post(() -> callback.onError(
                                "Gemini returned an empty response."));
                    } else {
                        mainHandler.post(() -> callback.onSuccess(text));
                    }
                } catch (Exception error) {
                    mainHandler.post(() -> callback.onError("Could not read the Gemini response."));
                } finally {
                    if (body != null) {
                        body.close();
                    }
                }
            }
        });
    }

    /**
     * 429 is the free-tier daily quota, 503 a temporary overload, 404 a retired model.
     * All three are worth one attempt on the fallback model.
     */
    private static boolean isRetryable(int code) {
        return code == 429 || code == 503 || code == 404;
    }

    private static JSONObject withoutThinkingConfig(JSONObject config) {
        if (config == null || !config.has("thinkingConfig")) {
            return config;
        }
        try {
            JSONObject copy = new JSONObject(config.toString());
            copy.remove("thinkingConfig");
            return copy;
        } catch (JSONException error) {
            return config;
        }
    }

    private String buildPayload(String systemInstruction, List<ChatMessage> history,
                                JSONArray userParts, JSONObject generationConfig)
            throws JSONException {
        JSONObject root = new JSONObject();

        root.put("system_instruction", new JSONObject().put("parts",
                new JSONArray().put(new JSONObject().put("text", systemInstruction))));

        JSONArray contents = new JSONArray();
        for (ChatMessage message : trimHistory(history)) {
            if (TextUtils.isEmpty(message.text)) {
                continue;
            }
            contents.put(new JSONObject()
                    .put("role", message.role == ChatMessage.Role.USER ? "user" : "model")
                    .put("parts", new JSONArray()
                            .put(new JSONObject().put("text", message.text))));
        }
        contents.put(new JSONObject()
                .put("role", "user")
                .put("parts", userParts));

        root.put("contents", contents);
        root.put("generationConfig", generationConfig != null
                ? generationConfig
                : new JSONObject()
                        .put("temperature", 0.4)
                        .put("maxOutputTokens", 1024));
        return root.toString();
    }

    private List<ChatMessage> trimHistory(List<ChatMessage> history) {
        List<ChatMessage> trimmed = new ArrayList<>();
        if (history == null || history.isEmpty()) {
            return trimmed;
        }
        int start = Math.max(0, history.size() - MAX_HISTORY_MESSAGES);
        for (int i = start; i < history.size(); i++) {
            trimmed.add(history.get(i));
        }
        while (!trimmed.isEmpty() && trimmed.get(0).role != ChatMessage.Role.USER) {
            trimmed.remove(0);
        }
        return trimmed;
    }

    private String extractText(String raw) {
        try {
            JSONObject root = new JSONObject(raw);
            JSONArray candidates = root.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) {
                return "";
            }
            JSONObject content = candidates.optJSONObject(0).optJSONObject("content");
            if (content == null) {
                return "";
            }
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null) {
                return "";
            }
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) {
                JSONObject part = parts.optJSONObject(i);
                if (part != null) {
                    builder.append(part.optString("text", ""));
                }
            }
            return builder.toString().trim();
        } catch (JSONException error) {
            return "";
        }
    }

    private String errorMessage(int code, String raw) {
        String detail = null;
        try {
            JSONObject error = new JSONObject(raw).optJSONObject("error");
            if (error != null) {
                detail = error.optString("message", null);
            }
        } catch (JSONException ignored) {
            // Fall through to the generic message.
        }

        if (code == 429) {
            return "Gemini rate limit reached. Wait a moment and try again.";
        }
        if (code == 401 || code == 403) {
            return "Gemini rejected the API key. Check GEMINI_API_KEY in local.properties.";
        }
        if (detail != null && !detail.isEmpty()) {
            return "Gemini error (" + code + "): " + detail;
        }
        return "Gemini error (" + code + ").";
    }
}
