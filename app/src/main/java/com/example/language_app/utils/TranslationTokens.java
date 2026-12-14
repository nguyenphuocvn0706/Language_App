package com.example.language_app.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Thay các token giữ chỗ sau khi ML Kit dịch.
public final class TranslationTokens {

    /** Ký tự có thể bị ML Kit chèn giữa các chữ của token. */
    private static final String SEPARATOR = "[\\s\\-_]*";

    private TranslationTokens() {
    }

    // Thay mọi lần xuất hiện của token bằng meaning.
    public static String replace(String translated, String token, String meaning) {
        if (translated == null || translated.isEmpty() || token == null || token.isEmpty()) {
            return translated;
        }
        return pattern(token)
                .matcher(translated)
                .replaceAll(Matcher.quoteReplacement(meaning == null ? "" : meaning));
    }

    /** Token khớp không phân biệt hoa/thường và cho phép dấu cách/gạch nối giữa các chữ. */
    static Pattern pattern(String token) {
        StringBuilder regex = new StringBuilder("(?i)");
        for (int i = 0; i < token.length(); i++) {
            if (i > 0) regex.append(SEPARATOR);
            regex.append(Pattern.quote(String.valueOf(token.charAt(i))));
        }
        return Pattern.compile(regex.toString());
    }
}
