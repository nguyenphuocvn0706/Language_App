package com.example.language_app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class TranslationTokensTest {

    @Test
    public void replacesTheExactToken() {
        assertEquals("Tôi thấy một đàn cá.",
                TranslationTokens.replace("Tôi thấy một ZQXQA.", "ZQXQA", "đàn cá"));
    }

    @Test
    public void ignoresCase() {
        assertEquals("đàn cá", TranslationTokens.replace("zqxqa", "ZQXQA", "đàn cá"));
        assertEquals("đàn cá", TranslationTokens.replace("ZqxQa", "ZQXQA", "đàn cá"));
    }

    @Test
    public void toleratesSpacesAndHyphensInsideTheToken() {
        assertEquals("đàn cá", TranslationTokens.replace("ZQXQ A", "ZQXQA", "đàn cá"));
        assertEquals("đàn cá", TranslationTokens.replace("ZQXQ-A", "ZQXQA", "đàn cá"));
        assertEquals("đàn cá", TranslationTokens.replace("Z Q X Q A", "ZQXQA", "đàn cá"));
    }

    @Test
    public void replacesEveryOccurrence() {
        assertEquals("đàn cá và đàn cá",
                TranslationTokens.replace("ZQXQA và ZQXQA", "ZQXQA", "đàn cá"));
    }

    @Test
    public void escapesReplacementCharacters() {
        assertEquals("giá $5 \\ 100%",
                TranslationTokens.replace("ZQXQA", "ZQXQA", "giá $5 \\ 100%"));
    }

    @Test
    public void doesNotTouchAnotherToken() {
        assertEquals("ZQXQB", TranslationTokens.replace("ZQXQB", "ZQXQA", "đàn cá"));
    }

    @Test
    public void keepsMissingInputUnchanged() {
        assertNull(TranslationTokens.replace(null, "ZQXQA", "đàn cá"));
        assertEquals("", TranslationTokens.replace("", "ZQXQA", "đàn cá"));
        assertEquals("ZQXQA", TranslationTokens.replace("ZQXQA", null, "đàn cá"));
        assertEquals("ZQXQA", TranslationTokens.replace("ZQXQA", "", "đàn cá"));
    }
}
