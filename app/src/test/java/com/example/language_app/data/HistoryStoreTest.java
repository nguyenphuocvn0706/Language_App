package com.example.language_app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class HistoryStoreTest {

    private static HistoryEntry entry(String id, String type, String title, String subtitle) {
        return new HistoryEntry(id, type, title, subtitle, title, subtitle,
                "", "", "", "", "Test", 1000L);
    }

    @Test
    public void prependsNewEntryDeduplicatesSameTypeAndCapsMax() {
        List<HistoryEntry> existing = Arrays.asList(
                entry("1", HistoryEntry.TYPE_WORD, "cup", "cốc"),
                entry("2", HistoryEntry.TYPE_TEXT, "hello world", "xin chào"),
                entry("3", HistoryEntry.TYPE_OBJECT, "fan", "quạt")
        );

        HistoryEntry dupWord = entry("4", HistoryEntry.TYPE_WORD, "Cup", "cốc uống nước");
        List<HistoryEntry> updated = HistoryStore.prependAndDeduplicate(existing, dupWord, 3);

        assertEquals(3, updated.size());
        assertEquals("4", updated.get(0).id);
        assertEquals("2", updated.get(1).id);
        assertEquals("3", updated.get(2).id);
    }

    @Test
    public void filtersByTypeAndSearchQueryCaseInsensitively() {
        List<HistoryEntry> all = Arrays.asList(
                entry("1", HistoryEntry.TYPE_WORD, "curiosity", "sự tò mò"),
                entry("2", HistoryEntry.TYPE_TEXT, "Good morning", "Chào buổi sáng"),
                entry("3", HistoryEntry.TYPE_OBJECT, "electric fan", "quạt điện")
        );

        assertEquals(3, HistoryStore.filter(all, null, "").size());
        assertEquals(1, HistoryStore.filter(all, HistoryEntry.TYPE_OBJECT, "").size());
        assertEquals("electric fan",
                HistoryStore.filter(all, HistoryEntry.TYPE_OBJECT, "").get(0).title);

        List<HistoryEntry> byVi = HistoryStore.filter(all, null, "tò mò");
        assertEquals(1, byVi.size());
        assertEquals("curiosity", byVi.get(0).title);

        assertTrue(HistoryStore.filter(Collections.emptyList(), null, "abc").isEmpty());
    }
}
