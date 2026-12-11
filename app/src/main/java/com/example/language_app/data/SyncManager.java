package com.example.language_app.data;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

import com.example.language_app.AuthApi;
import com.example.language_app.DeckStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** Đồng bộ thủ công bộ thẻ và từ đã lưu với tài khoản hiện tại. */
public final class SyncManager {
    private static final String PREFS = "deck_sync";
    private static final String KEY_OWNER = "owner_id";
    private static final String KEY_WIFI_ONLY = "wifi_only";
    private static final String KEY_LAST_TIME = "last_time";
    private static final String KEY_SIGNATURE = "last_signature";
    private static final String KEY_AUTO = "auto_sync";
    private static long lastAutoAttempt;
    private static boolean autoBusy;

    public interface Callback {
        void onComplete(boolean success, String message);
    }

    private SyncManager() { }

    public static boolean wifiOnly(Context context) {
        return prefs(context).getBoolean(KEY_WIFI_ONLY, false);
    }

    public static void setWifiOnly(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_WIFI_ONLY, value).apply();
    }

    public static boolean autoEnabled(Context context) {
        return prefs(context).getBoolean(KEY_AUTO, false);
    }

    public static void setAutoEnabled(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_AUTO, value).apply();
    }

    /** Đồng bộ khi app đang mở; giới hạn tần suất và chỉ dùng tài khoản đã xác nhận. */
    public static void maybeAutoSync(Activity activity) {
        long now = System.currentTimeMillis();
        if (!autoEnabled(activity) || !hasSynced(activity)
                || activity.getSharedPreferences("auth", Context.MODE_PRIVATE)
                        .getString("token", "").isEmpty() || autoBusy
                || now - lastAutoAttempt < 5 * 60 * 1000L) return;
        autoBusy = true;
        lastAutoAttempt = now;
        sync(activity, (success, message) -> autoBusy = false);
    }

    public static boolean needsBinding(Context context) {
        return prefs(context).getString(KEY_OWNER, "").isEmpty();
    }

    public static boolean hasSynced(Context context) {
        return !accountMismatch(context) && prefs(context).getLong(KEY_LAST_TIME, 0L) > 0L;
    }

    public static boolean accountMismatch(Context context) {
        String owner = prefs(context).getString(KEY_OWNER, "");
        String current = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("user_id", "");
        return !owner.isEmpty() && !owner.equals(current);
    }

    public static boolean hasPending(Context context) {
        return hasSynced(context) && !signature(buildPayload(context))
                .equals(prefs(context).getString(KEY_SIGNATURE, ""));
    }

    public static String status(Context context) {
        if (accountMismatch(context)) return "Dữ liệu trên máy đã gắn với tài khoản khác.";
        long last = prefs(context).getLong(KEY_LAST_TIME, 0L);
        if (last == 0L) return "Chưa đồng bộ với tài khoản.";
        String time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(new Date(last));
        boolean pending = hasPending(context);
        return "Lần đồng bộ: " + time + "\n"
                + (pending ? "Có thay đổi chưa đồng bộ." : "Đã đồng bộ, không có thay đổi mới.");
    }

    public static void sync(Activity activity, Callback callback) {
        String userId = activity.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("user_id", "");
        String token = activity.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("token", "");
        if (token.isEmpty() || userId.isEmpty()) {
            callback.onComplete(false, "Hãy đăng nhập để đồng bộ.");
            return;
        }
        String owner = prefs(activity).getString(KEY_OWNER, "");
        if (!owner.isEmpty() && !owner.equals(userId)) {
            callback.onComplete(false, "Dữ liệu trên máy đã gắn với tài khoản khác.");
            return;
        }
        ConnectivityManager manager = (ConnectivityManager)
                activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities network = manager == null ? null
                : manager.getNetworkCapabilities(manager.getActiveNetwork());
        if (network == null || !network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            callback.onComplete(false, "Thiết bị chưa có Internet.");
            return;
        }
        if (wifiOnly(activity) && !network.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            callback.onComplete(false, "Hãy kết nối Wi-Fi hoặc tắt tùy chọn chỉ dùng Wi-Fi.");
            return;
        }
        JSONObject payload = buildPayload(activity);
        AuthApi.authenticated(activity, "POST", "/api/sync", payload, (status, body) -> {
            if (status != 200) {
                callback.onComplete(false, body.optString("error", "Không đồng bộ được dữ liệu."));
                return;
            }
            JSONArray decks = body.optJSONArray("decks");
            JSONArray words = body.optJSONArray("words");
            JSONArray history = body.optJSONArray("history");
            if (decks == null || words == null || history == null) {
                callback.onComplete(false, "Phản hồi đồng bộ không hợp lệ.");
                return;
            }
            try {
                DeckStore.mergeFromSync(activity, decks);
                LocalCardRepository cards = new LocalCardRepository(activity);
                cards.mergeFromSync(words);
                HistoryStore.mergeFromSync(activity, history);
                for (DeckStore.Deck deck : DeckStore.allForSync(activity)) {
                    if (deck.deletedAt > 0L) {
                        cards.markDeckDeleted(deck.id, deck.deletedAt);
                    }
                }
                prefs(activity).edit()
                        .putString(KEY_OWNER, userId)
                        .putLong(KEY_LAST_TIME, System.currentTimeMillis())
                        .putString(KEY_SIGNATURE, signature(buildPayload(activity)))
                        .apply();
                callback.onComplete(true, "Đã đồng bộ " + decks.length()
                        + " bộ thẻ, " + words.length() + " từ và "
                        + HistoryStore.load(activity).size() + " lượt tra cứu.");
            } catch (Exception error) {
                callback.onComplete(false, "Dữ liệu đã lên máy chủ nhưng chưa cập nhật được trên máy.");
            }
        });
    }

    private static JSONObject buildPayload(Context context) {
        JSONObject payload = new JSONObject();
        JSONArray decks = new JSONArray();
        JSONArray words = new JSONArray();
        JSONArray history = new JSONArray();
        for (DeckStore.Deck deck : DeckStore.allForSync(context)) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", deck.id);
                obj.put("name", deck.name);
                obj.put("description", deck.description == null ? "" : deck.description);
                obj.put("icon", deck.icon == null ? "cup" : deck.icon);
                obj.put("updatedAt", deck.updatedAt);
                obj.put("deletedAt", deck.deletedAt);
                decks.put(obj);
            } catch (Exception ignored) { }
        }
        List<SavedWord> cards = new LocalCardRepository(context).allForSync();
        for (SavedWord card : cards) {
            if (card.deckId == null || card.deckId.isEmpty()
                    || card.word == null || card.word.isEmpty()) continue;
            JSONObject obj = new JSONObject();
            try {
                obj.put("deckId", card.deckId);
                obj.put("word", card.word);
                obj.put("phonetic", card.phonetic == null ? "" : card.phonetic);
                obj.put("meaningVi", card.meaningVi == null ? "" : card.meaningVi);
                obj.put("definitionEn", card.definitionEn == null ? "" : card.definitionEn);
                obj.put("exampleEn", card.exampleEn == null ? "" : card.exampleEn);
                obj.put("sentence", card.sentence == null ? "" : card.sentence);
                obj.put("updatedAt", card.updatedAt);
                obj.put("deletedAt", card.deletedAt);
                words.put(obj);
            } catch (Exception ignored) { }
        }
        for (HistoryEntry entry : HistoryStore.allForSync(context)) {
            if (entry.id == null || entry.id.isEmpty() || entry.title == null
                    || entry.title.isEmpty()) continue;
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", entry.id);
                obj.put("type", entry.type);
                obj.put("title", entry.title);
                obj.put("subtitle", entry.subtitle);
                obj.put("detail", entry.detail);
                obj.put("context", entry.context);
                obj.put("translation", entry.translation);
                obj.put("createdAt", entry.createdAt);
                obj.put("deletedAt", entry.deletedAt);
                history.put(obj);
            } catch (Exception ignored) { }
        }
        try {
            payload.put("decks", decks);
            payload.put("words", words);
            payload.put("history", history);
        } catch (Exception ignored) { }
        return payload;
    }

    private static String signature(JSONObject payload) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(payload.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte value : hash) result.append(String.format("%02x", value & 0xff));
            return result.toString();
        } catch (Exception error) {
            return "";
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
