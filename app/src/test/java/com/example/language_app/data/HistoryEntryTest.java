package com.example.language_app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class HistoryEntryTest {

    private static HistoryEntry entry(String type, String title, String context) {
        HistoryEntry entry = new HistoryEntry();
        entry.type = type;
        entry.title = title;
        entry.context = context;
        return entry;
    }

    @Test
    public void dedupeKeyIgnoresCaseAndExtraSpaces() {
        HistoryEntry first = entry(HistoryEntry.TYPE_WORD, "  School ", "A school of fish.");
        HistoryEntry second = entry(HistoryEntry.TYPE_WORD, "school", "a   SCHOOL of fish.");

        assertEquals(first.dedupeKey(), second.dedupeKey());
    }

    @Test
    public void dedupeKeySeparatesTypes() {
        HistoryEntry word = entry(HistoryEntry.TYPE_WORD, "school", "context");
        HistoryEntry text = entry(HistoryEntry.TYPE_TEXT, "school", "context");

        assertNotEquals(word.dedupeKey(), text.dedupeKey());
    }

    @Test
    public void dedupeKeySeparatesContexts() {
        HistoryEntry first = entry(HistoryEntry.TYPE_WORD, "school", "A school of fish.");
        HistoryEntry second = entry(HistoryEntry.TYPE_WORD, "school", "The school is closed.");

        assertNotEquals(first.dedupeKey(), second.dedupeKey());
    }
}
