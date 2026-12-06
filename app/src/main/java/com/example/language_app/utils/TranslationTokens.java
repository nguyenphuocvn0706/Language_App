package com.example.language_app.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Thay các token giữ chỗ sau khi ML Kit dịch.
 *
 * <p>Khi một cụm đã biết nghĩa, app thay cụm bằng token (ví dụ {@code ZQXQA}) trước khi
 * dịch phần còn lại. ML Kit có thể đổi hoa/thường hoặc chèn dấu cách/gạch nối vào token,
 * nên việc so khớp phải chịu được các biến thể đó thay vì chỉ tìm chuỗi chính xác.
 */
public final class TranslationTokens {

    /** Ký tự có thể bị ML Kit chèn giữa các chữ của token. */
    private static final String SEPARATOR = "[\\s\\-_]*";

    private TranslationTokens() {
    }

    /**
     * Thay mọi lần xuất hiện của {@code token} bằng {@code meaning}.
     *
     * @return chuỗi đã thay, hoặc nguyên {@code translated} nếu thiếu dữ liệu
     */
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
