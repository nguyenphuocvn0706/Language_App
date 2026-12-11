package com.example.language_app.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class StudyStatsStoreTest {

    @Test
    public void computesConsecutiveStreakIncludingToday() {
        long now = 1_760_000_000_000L;
        long day = TimeUnit.DAYS.toMillis(1);
        Map<String, Integer> map = new HashMap<>();
        map.put(StudyStatsStore.dayKey(now), 120);
        map.put(StudyStatsStore.dayKey(now - day), 300);
        map.put(StudyStatsStore.dayKey(now - 2 * day), 60);
        // gap on day - 3
        map.put(StudyStatsStore.dayKey(now - 4 * day), 500);

        assertEquals(3, StudyStatsStore.computeStreakDays(map, now));
    }

    @Test
    public void preservesStreakIfStudiedYesterdayButNotYetToday() {
        long now = 1_760_000_000_000L;
        long day = TimeUnit.DAYS.toMillis(1);
        Map<String, Integer> map = new HashMap<>();
        map.put(StudyStatsStore.dayKey(now - day), 240);
        map.put(StudyStatsStore.dayKey(now - 2 * day), 180);

        assertEquals(2, StudyStatsStore.computeStreakDays(map, now));
    }

    @Test
    public void returnsZeroWhenStreakBroken() {
        long now = 1_760_000_000_000L;
        long day = TimeUnit.DAYS.toMillis(1);
        Map<String, Integer> map = new HashMap<>();
        map.put(StudyStatsStore.dayKey(now - 2 * day), 180);

        assertEquals(0, StudyStatsStore.computeStreakDays(map, now));
    }
}
