package com.example.language_app.utils;

import com.example.language_app.data.SavedWord;

import java.util.concurrent.TimeUnit;

/**
 * Bộ lập lịch ôn tập ngắt quãng (SRS biến thể SM-2) thuần Java khớp 3 nút đánh giá
 * của màn hình ôn thẻ:
 * <ul>
 *     <li>{@link Rating#LEARNING} ("Đang học"): ôn lại sau 10 phút và đưa lại vào cuối phiên.</li>
 *     <li>{@link Rating#REMEMBERED} ("Đã nhớ"): tăng khoảng cách ôn dần (1 → 3 → prev*ease),
 *     trạng thái {@link SavedWord#STATE_REMEMBERED}.</li>
 *     <li>{@link Rating#MASTERED} ("Đã vững"): bước nhảy lớn (4 → 10 → prev*ease*1.3),
 *     trạng thái {@link SavedWord#STATE_MASTERED}.</li>
 * </ul>
 */
public final class SrsScheduler {

    public enum Rating {
        LEARNING,
        REMEMBERED,
        MASTERED
    }

    public static final float DEFAULT_EASE = 2.5f;
    public static final float MIN_EASE = 1.3f;
    public static final float MAX_EASE = 3.2f;
    private static final long RELEARN_DELAY_MS = TimeUnit.MINUTES.toMillis(10);
    private static final long DAY_MS = TimeUnit.DAYS.toMillis(1);

    public static final class Outcome {
        public final int state;
        public final int intervalDays;
        public final float easeFactor;
        public final int repetitions;
        public final int lapses;
        public final long nextReviewAt;

        public Outcome(int state, int intervalDays, float easeFactor,
                       int repetitions, int lapses, long nextReviewAt) {
            this.state = state;
            this.intervalDays = intervalDays;
            this.easeFactor = easeFactor;
            this.repetitions = repetitions;
            this.lapses = lapses;
            this.nextReviewAt = nextReviewAt;
        }
    }

    private SrsScheduler() {
    }

    public static Outcome review(SavedWord card, Rating rating, long nowMs) {
        int prevInterval = card == null ? 0 : Math.max(0, card.intervalDays);
        float prevEase = card == null || card.easeFactor < MIN_EASE
                ? DEFAULT_EASE : card.easeFactor;
        int prevReps = card == null ? 0 : Math.max(0, card.repetitions);
        int prevLapses = card == null ? 0 : Math.max(0, card.lapses);

        if (rating == Rating.LEARNING) {
            float ease = clampEase(prevEase - 0.2f);
            return new Outcome(
                    SavedWord.STATE_LEARNING,
                    0,
                    ease,
                    0,
                    prevLapses + 1,
                    nowMs + RELEARN_DELAY_MS
            );
        }

        if (rating == Rating.REMEMBERED) {
            int reps = prevReps + 1;
            int interval;
            if (reps == 1) {
                interval = 1;
            } else if (reps == 2) {
                interval = 3;
            } else {
                interval = Math.max(prevInterval + 1, Math.round(prevInterval * prevEase));
            }
            float ease = clampEase(prevEase);
            int state = (reps >= 3 && interval >= 14)
                    ? SavedWord.STATE_MASTERED
                    : SavedWord.STATE_REMEMBERED;
            return new Outcome(
                    state,
                    interval,
                    ease,
                    reps,
                    prevLapses,
                    nowMs + interval * DAY_MS
            );
        }

        // Rating.MASTERED ("Đã vững")
        int reps = prevReps + 1;
        int interval;
        if (reps == 1) {
            interval = 4;
        } else if (reps == 2) {
            interval = 10;
        } else {
            interval = Math.max(prevInterval + 2, Math.round(prevInterval * prevEase * 1.3f));
        }
        float ease = clampEase(prevEase + 0.15f);
        return new Outcome(
                SavedWord.STATE_MASTERED,
                interval,
                ease,
                reps,
                prevLapses,
                nowMs + interval * DAY_MS
        );
    }

    /** Áp dụng kết quả ôn tập trực tiếp lên {@link SavedWord}. */
    public static void apply(SavedWord card, Rating rating, long nowMs) {
        if (card == null) return;
        Outcome outcome = review(card, rating, nowMs);
        card.srsState = outcome.state;
        card.intervalDays = outcome.intervalDays;
        card.easeFactor = outcome.easeFactor;
        card.repetitions = outcome.repetitions;
        card.lapses = outcome.lapses;
        card.nextReviewAt = outcome.nextReviewAt;
        card.lastReviewedAt = nowMs;
        card.updatedAt = nowMs;
    }

    /** Kiểm tra thẻ đã đến hạn ôn tại thời điểm {@code nowMs} hay chưa. */
    public static boolean isDue(SavedWord card, long nowMs) {
        if (card == null || card.deletedAt != 0L) return false;
        return card.nextReviewAt <= 0L || card.nextReviewAt <= nowMs;
    }

    /** Nhãn khoảng thời gian ngắn hiển thị trên từng nút đánh giá. */
    public static String nextIntervalLabel(SavedWord card, Rating rating, long nowMs) {
        Outcome outcome = review(card, rating, nowMs);
        if (outcome.intervalDays <= 0) {
            return "10 phút nữa";
        }
        if (outcome.intervalDays == 1) {
            return "1 ngày nữa";
        }
        return outcome.intervalDays + " ngày nữa";
    }

    private static float clampEase(float ease) {
        return Math.max(MIN_EASE, Math.min(MAX_EASE, ease));
    }
}
