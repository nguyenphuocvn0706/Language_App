package com.example.language_app;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.mlkit.nl.translate.TranslateLanguage;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local list of the offline translation packs the user wants to keep.
 * The packs themselves are Google ML Kit models; this store only remembers
 * which languages are listed in the "Ngôn ngữ &amp; đồng bộ" screen.
 */
public final class LanguagePackStore {

    public static final String TARGET = TranslateLanguage.VIETNAMESE;

    private static final String PREFS = "language_packs";
    private static final String KEY_PACKS = "packs";
    private static final String KEY_AUTO_WIFI = "auto_wifi";
    private static final String KEY_SOURCE_LANG = "source_lang";

    /** code, Vietnamese name, short badge. Target (Vietnamese) is never a source. */
    private static final String[][] CATALOG = {
            {TranslateLanguage.ENGLISH, "Anh", "EN"},
            {TranslateLanguage.JAPANESE, "Nhật", "JA"},
            {TranslateLanguage.FRENCH, "Pháp", "FR"},
            {TranslateLanguage.KOREAN, "Hàn", "KO"},
            {TranslateLanguage.CHINESE, "Trung", "ZH"},
            {TranslateLanguage.SPANISH, "Tây Ban Nha", "ES"},
            {TranslateLanguage.GERMAN, "Đức", "DE"},
            {TranslateLanguage.ITALIAN, "Ý", "IT"},
            {TranslateLanguage.PORTUGUESE, "Bồ Đào Nha", "PT"},
            {TranslateLanguage.RUSSIAN, "Nga", "RU"},
            {TranslateLanguage.THAI, "Thái", "TH"},
            {TranslateLanguage.HINDI, "Hindi", "HI"},
            {TranslateLanguage.INDONESIAN, "Indonesia", "ID"},
            {TranslateLanguage.ARABIC, "Ả Rập", "AR"},
            {TranslateLanguage.TURKISH, "Thổ Nhĩ Kỳ", "TR"},
            {TranslateLanguage.DUTCH, "Hà Lan", "NL"},
            {TranslateLanguage.POLISH, "Ba Lan", "PL"},
            {TranslateLanguage.UKRAINIAN, "Ukraina", "UK"},
            {TranslateLanguage.SWEDISH, "Thụy Điển", "SV"},
            {TranslateLanguage.DANISH, "Đan Mạch", "DA"},
            {TranslateLanguage.NORWEGIAN, "Na Uy", "NO"},
            {TranslateLanguage.FINNISH, "Phần Lan", "FI"},
            {TranslateLanguage.CZECH, "Séc", "CS"},
            {TranslateLanguage.ROMANIAN, "Rumani", "RO"},
            {TranslateLanguage.HUNGARIAN, "Hungary", "HU"},
            {TranslateLanguage.GREEK, "Hy Lạp", "EL"},
            {TranslateLanguage.HEBREW, "Do Thái", "HE"},
            {TranslateLanguage.MALAY, "Mã Lai", "MS"},
    };

    public static final class Pack {
        public final String code;
        public final String name;
        public final String badge;

        public Pack(String code, String name, String badge) {
            this.code = code;
            this.name = name;
            this.badge = badge;
        }
    }

    private LanguagePackStore() {
    }

    public static List<Pack> load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_PACKS, null);
        if (json == null) {
            List<Pack> seeds = seeds();
            save(context, seeds);
            return seeds;
        }

        List<Pack> packs = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) continue;
                String code = object.optString("code", "");
                if (code.isEmpty() || TARGET.equals(code)) continue;
                Pack pack = packFor(code);
                if (pack != null) packs.add(pack);
            }
        } catch (JSONException ignored) {
            List<Pack> seeds = seeds();
            save(context, seeds);
            return seeds;
        }
        return packs;
    }

    public static void save(Context context, List<Pack> packs) {
        JSONArray array = new JSONArray();
        for (Pack pack : packs) {
            JSONObject object = new JSONObject();
            try {
                object.put("code", pack.code);
            } catch (JSONException ignored) {
                continue;
            }
            array.put(object);
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PACKS, array.toString())
                .apply();
    }

    public static boolean autoWifi(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_WIFI, true);
    }

    public static void setAutoWifi(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_AUTO_WIFI, enabled)
                .apply();
    }

    public static String selectedSourceLanguage(Context context) {
        String code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_SOURCE_LANG, TranslateLanguage.ENGLISH);
        return (code == null || code.isEmpty() || TARGET.equals(code))
                ? TranslateLanguage.ENGLISH : code;
    }

    public static void setSelectedSourceLanguage(Context context, String code) {
        if (code == null || code.isEmpty() || TARGET.equals(code)) return;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SOURCE_LANG, code)
                .apply();
    }

    /** Languages the user has not added yet, in display order. */
    public static List<Pack> available(List<Pack> current) {
        List<Pack> result = new ArrayList<>();
        for (String[] entry : CATALOG) {
            boolean used = false;
            for (Pack pack : current) {
                if (pack.code.equals(entry[0])) {
                    used = true;
                    break;
                }
            }
            if (!used) result.add(new Pack(entry[0], entry[1], entry[2]));
        }
        return result;
    }

    public static Pack packFor(String code) {
        for (String[] entry : CATALOG) {
            if (entry[0].equals(code)) {
                return new Pack(entry[0], entry[1], entry[2]);
            }
        }
        return null;
    }

    private static List<Pack> seeds() {
        List<Pack> seeds = new ArrayList<>(3);
        seeds.add(packFor(TranslateLanguage.ENGLISH));
        seeds.add(packFor(TranslateLanguage.JAPANESE));
        seeds.add(packFor(TranslateLanguage.FRENCH));
        return seeds;
    }
}
