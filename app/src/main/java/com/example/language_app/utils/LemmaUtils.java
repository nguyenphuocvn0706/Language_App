package com.example.language_app.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Small, dependency-free helpers for dictionary lookups. Kept separate from
 * {@link WordInsightRepository} so they can be unit tested on the JVM.
 */
public final class LemmaUtils {

    /**
     * Common irregular verbs. Idioms lean on them heavily ("gave up", "broke the ice",
     * "took it for granted") and the suffix rules below cannot recover the base form.
     */
    private static final Map<String, String> IRREGULAR = new HashMap<>();

    static {
        String[][] pairs = {
                {"gave", "give"}, {"given", "give"},
                {"broke", "break"}, {"broken", "break"},
                {"took", "take"}, {"taken", "take"},
                {"came", "come"}, {"went", "go"}, {"gone", "go"},
                {"made", "make"}, {"got", "get"}, {"gotten", "get"},
                {"said", "say"}, {"saw", "see"}, {"seen", "see"},
                {"knew", "know"}, {"known", "know"}, {"thought", "think"},
                {"found", "find"}, {"held", "hold"}, {"kept", "keep"},
                {"left", "leave"}, {"lost", "lose"}, {"met", "meet"},
                {"paid", "pay"}, {"ran", "run"}, {"sold", "sell"},
                {"sent", "send"}, {"spent", "spend"}, {"stood", "stand"},
                {"struck", "strike"}, {"told", "tell"}, {"understood", "understand"},
                {"wore", "wear"}, {"worn", "wear"}, {"won", "win"},
                {"wrote", "write"}, {"written", "write"}, {"fell", "fall"},
                {"fallen", "fall"}, {"felt", "feel"}, {"fought", "fight"},
                {"caught", "catch"}, {"taught", "teach"}, {"brought", "bring"},
                {"bought", "buy"}, {"built", "build"}, {"lent", "lend"},
                {"bent", "bend"}, {"meant", "mean"}, {"dealt", "deal"},
                {"lay", "lie"}, {"lain", "lie"}, {"rose", "rise"},
                {"risen", "rise"}, {"shook", "shake"}, {"shaken", "shake"},
                {"spoke", "speak"}, {"spoken", "speak"}, {"stole", "steal"},
                {"stolen", "steal"}, {"threw", "throw"}, {"thrown", "throw"},
                {"flew", "fly"}, {"flown", "fly"}, {"drew", "draw"},
                {"drawn", "draw"}, {"grew", "grow"}, {"grown", "grow"},
                {"blew", "blow"}, {"blown", "blow"}, {"drove", "drive"},
                {"driven", "drive"}, {"rode", "ride"}, {"ridden", "ride"},
                {"ate", "eat"}, {"eaten", "eat"}, {"drank", "drink"},
                {"drunk", "drink"}, {"sang", "sing"}, {"sung", "sing"},
                {"swam", "swim"}, {"swum", "swim"}, {"began", "begin"},
                {"begun", "begin"}, {"hung", "hang"}, {"dug", "dig"},
                {"stuck", "stick"}, {"stung", "sting"}, {"sank", "sink"},
                {"sunk", "sink"}, {"bit", "bite"}, {"bitten", "bite"}, {"hid", "hide"},
                {"hidden", "hide"}, {"beat", "beat"}, {"beaten", "beat"},
                {"became", "become"}, {"bled", "bleed"},
        };
        for (String[] pair : pairs) {
            IRREGULAR.put(pair[0], pair[1]);
        }
    }

    private LemmaUtils() {
    }

    public static String normalize(String word) {
        return word == null ? "" : word.toLowerCase(Locale.ROOT).replace('\u2019', '\'');
    }

    /**
     * Crude English lemmatisation so "running", "studies", or "boxes" can still find
     * a dictionary entry. Returns the original word first.
     */
    public static List<String> lemmaCandidates(String rawWord) {
        String word = normalize(rawWord);
        Set<String> candidates = new LinkedHashSet<>();
        if (word.isEmpty()) {
            return new ArrayList<>();
        }
        candidates.add(word);

        String irregular = IRREGULAR.get(word);
        if (irregular != null) {
            candidates.add(irregular);
        }

        if (word.endsWith("'s")) {
            candidates.add(word.substring(0, word.length() - 2));
        }
        if (word.endsWith("s'")) {
            candidates.add(word.substring(0, word.length() - 2));
        }
        if (word.endsWith("ies") && word.length() > 4) {
            candidates.add(word.substring(0, word.length() - 3) + "y");
        }
        if (word.endsWith("es") && word.length() > 3) {
            candidates.add(word.substring(0, word.length() - 2));
        }
        if (word.endsWith("s") && !word.endsWith("ss") && word.length() > 2) {
            candidates.add(word.substring(0, word.length() - 1));
        }
        if (word.endsWith("ing") && word.length() > 4) {
            String base = word.substring(0, word.length() - 3);
            candidates.add(base);
            candidates.add(base + "e");
            if (hasDoubledEnding(base)) {
                candidates.add(base.substring(0, base.length() - 1));
            }
        }
        if (word.endsWith("ed") && word.length() > 3) {
            String base = word.substring(0, word.length() - 2);
            candidates.add(base);
            candidates.add(base + "e");
            if (hasDoubledEnding(base)) {
                candidates.add(base.substring(0, base.length() - 1));
            }
        }
        if (word.endsWith("ly") && word.length() > 3) {
            candidates.add(word.substring(0, word.length() - 2));
        }

        candidates.remove("");
        return new ArrayList<>(candidates);
    }

    private static boolean hasDoubledEnding(String text) {
        return text.length() > 2
                && text.charAt(text.length() - 1) == text.charAt(text.length() - 2);
    }
}
