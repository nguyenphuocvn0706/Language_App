package com.example.language_app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.language_app.data.SavedWord;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

public class SrsSchedulerTest {

    @Test
    public void newCardIsDueImmediatelyAndAdvancesOnRemembered() {
        long now = 1_700_000_000_000L;
        SavedWord card = new SavedWord("curiosity");
        assertTrue(SrsScheduler.isDue(card, now));

        // 1st review: 1 day, STATE_REMEMBERED
        SrsScheduler.apply(card, SrsScheduler.Rating.REMEMBERED, now);
        assertEquals(SavedWord.STATE_REMEMBERED, card.srsState);
        assertEquals(1, card.intervalDays);
        assertEquals(1, card.repetitions);
        assertFalse(SrsScheduler.isDue(card, now + TimeUnit.HOURS.toMillis(12)));
        assertTrue(SrsScheduler.isDue(card, now + TimeUnit.DAYS.toMillis(1)));

        // 2nd review: 3 days
        long day1 = now + TimeUnit.DAYS.toMillis(1);
        SrsScheduler.apply(card, SrsScheduler.Rating.REMEMBERED, day1);
        assertEquals(3, card.intervalDays);
        assertEquals(2, card.repetitions);

        // 3rd review: round(3 * 2.5) = 8 days
        long day4 = day1 + TimeUnit.DAYS.toMillis(3);
        SrsScheduler.apply(card, SrsScheduler.Rating.REMEMBERED, day4);
        assertEquals(8, card.intervalDays);
        assertEquals(SavedWord.STATE_REMEMBERED, card.srsState);

        // 4th review: round(8 * 2.5) = 20 days -> promoted to STATE_MASTERED
        long day12 = day4 + TimeUnit.DAYS.toMillis(8);
        SrsScheduler.apply(card, SrsScheduler.Rating.REMEMBERED, day12);
        assertEquals(20, card.intervalDays);
        assertEquals(SavedWord.STATE_MASTERED, card.srsState);
    }

    @Test
    public void masteredRatingPromotesImmediatelyWithLongerInterval() {
        long now = 1_700_000_000_000L;
        SavedWord card = new SavedWord("lamp");

        SrsScheduler.apply(card, SrsScheduler.Rating.MASTERED, now);
        assertEquals(SavedWord.STATE_MASTERED, card.srsState);
        assertEquals(4, card.intervalDays);
        assertTrue(card.easeFactor > SrsScheduler.DEFAULT_EASE);
    }

    @Test
    public void learningRatingResetsStreakAndSchedulesShortRelearn() {
        long now = 1_700_000_000_000L;
        SavedWord card = new SavedWord("mug");
        SrsScheduler.apply(card, SrsScheduler.Rating.MASTERED, now);

        SrsScheduler.apply(card, SrsScheduler.Rating.LEARNING, now);
        assertEquals(SavedWord.STATE_LEARNING, card.srsState);
        assertEquals(0, card.intervalDays);
        assertEquals(0, card.repetitions);
        assertEquals(1, card.lapses);
        assertEquals("10 phút nữa",
                SrsScheduler.nextIntervalLabel(card, SrsScheduler.Rating.LEARNING, now));
        assertTrue(SrsScheduler.isDue(card, now + TimeUnit.MINUTES.toMillis(10)));
    }
}
