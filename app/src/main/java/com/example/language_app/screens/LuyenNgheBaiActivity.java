package com.example.language_app.screens;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.AppNotice;
import com.example.language_app.data.ListeningProgressStore;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Các bài đọc và câu hỏi được đóng gói trong ứng dụng để học khi ngoại tuyến. */
public class LuyenNgheBaiActivity extends AppCompatActivity {
    private static final int INK = Color.rgb(35, 61, 50);
    private static final int GREEN = Color.rgb(52, 116, 84);
    private static final int MUTED = Color.rgb(117, 128, 120);
    private static final int CREAM = Color.rgb(248, 247, 240);
    private static final Pattern WORD = Pattern.compile("[A-Za-z]+(?:['’][A-Za-z]+)?");

    private static final class Question {
        final String prompt;
        final String[] choices;
        final int answer;
        Question(String prompt, int answer, String... choices) {
            this.prompt = prompt;
            this.choices = choices;
            this.answer = answer;
        }
    }

    private static final class Lesson {
        final String title, topic, level, passage;
        final Question[] questions;
        Lesson(String title, String topic, String level, String passage, Question... questions) {
            this.title = title;
            this.topic = topic;
            this.level = level;
            this.passage = passage;
            this.questions = questions;
        }
    }

    private static final Lesson[] LESSONS = {
        new Lesson("At the Café", "Gọi đồ uống", "Dễ",
                "Mia: Good morning. Can I have a small hot chocolate, please? Barista: Of course. Would you like a cookie too? Mia: No, thank you. How much is the drink? Barista: It is three dollars. Mia: Here you are.",
                new Question("What does Mia order?", 1, "Coffee", "Hot chocolate", "Tea"),
                new Question("What size does she choose?", 0, "Small", "Medium", "Large"),
                new Question("How much is the drink?", 2, "One dollar", "Two dollars", "Three dollars")),
        new Lesson("Meeting a Friend", "Hẹn gặp bạn", "Dễ",
                "Ben: Hi, Lily. Are we still meeting at the park today? Lily: Yes, but I will be ten minutes late. Ben: No problem. I will wait near the main gate. Lily: Great. Please bring your blue ball so we can play after lunch.",
                new Question("Where will they meet?", 1, "At school", "At the park", "At a café"),
                new Question("How late will Lily be?", 0, "Ten minutes", "Twenty minutes", "One hour"),
                new Question("What should Ben bring?", 2, "A book", "A camera", "A blue ball")),
        new Lesson("A Train Announcement", "Đi lại", "Trung bình",
                "Attention, passengers. The train to Riverside will leave from platform four at nine fifteen. It will stop at Central Station and Oak Street. Please keep your tickets ready. The next train to Riverside will leave one hour later.",
                new Question("Which platform does the train leave from?", 2, "Platform two", "Platform three", "Platform four"),
                new Question("When does the train leave?", 1, "Nine o'clock", "Nine fifteen", "Nine thirty"),
                new Question("Where will it stop?", 0, "Central Station", "Hill Road", "West Market")),
        new Lesson("The Weekend Plan", "Kế hoạch cuối tuần", "Trung bình",
                "Sara: What are you doing on Saturday, Alex? Alex: I am visiting the science museum with my cousin. Sara: That sounds fun. Are you going in the morning? Alex: No, we bought tickets for two in the afternoon. After the museum, we will have dinner downtown.",
                new Question("Who is going with Alex?", 1, "His sister", "His cousin", "His teacher"),
                new Question("Where are they going?", 0, "The science museum", "The zoo", "The library"),
                new Question("When are their tickets for?", 2, "Ten in the morning", "Noon", "Two in the afternoon")),
        new Lesson("A Voice Message", "Tin nhắn thoại", "Khó",
                "Hi, Nora. This is Sam. I left the report on your desk, but I noticed one chart is missing. I have emailed you the updated chart. Please add it before the meeting starts at three. If you need help, call me before half past two because I will be driving after that.",
                new Question("What is missing from the report?", 0, "A chart", "A photo", "A page"),
                new Question("When does the meeting start?", 2, "At two", "At half past two", "At three"),
                new Question("Why should Nora call before half past two?", 1, "Sam has a meeting", "Sam will be driving", "Sam will be sleeping")),
        new Lesson("The Community Event", "Sự kiện cộng đồng", "Khó",
                "Our neighborhood library is hosting a book exchange next Sunday. Bring up to three books in good condition. Volunteers will check them at the entrance and give you one ticket for each book. You can use those tickets to choose other books. The event starts at ten, but volunteers should arrive at nine to prepare the tables.",
                new Question("What is the event?", 2, "A book sale", "A writing class", "A book exchange"),
                new Question("How many books can each person bring?", 0, "Up to three", "Up to five", "As many as they want"),
                new Question("When should volunteers arrive?", 1, "At eight", "At nine", "At ten"))
    };

    private LinearLayout content;
    private int currentLesson = -1;
    private TextToSpeech tts;
    private boolean ttsReady;
    private float playbackRate;

    private static final String RATE_PREFS = "listening_settings";
    private static final String RATE_KEY = "playback_rate";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        playbackRate = Math.max(0.5f, Math.min(3f,
                getSharedPreferences(RATE_PREFS, MODE_PRIVATE).getFloat(RATE_KEY, 1f)));
        renderList();
        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || tts == null) return;
            int available = tts.setLanguage(Locale.US);
            ttsReady = available != TextToSpeech.LANG_MISSING_DATA
                    && available != TextToSpeech.LANG_NOT_SUPPORTED;
        });
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }

    private void play(String text, float rate) {
        if (!ttsReady || tts == null) {
            AppNotice.show(this, "Thiết bị chưa có giọng đọc tiếng Anh. Hãy cài dữ liệu Text-to-Speech.");
            return;
        }
        tts.setSpeechRate(rate);
        // Tên nhân vật vẫn hiện trong lời thoại sau bài, nhưng không được đọc thành tiếng.
        String spokenText = text.replaceAll("(?<!\\S)[A-Z][a-z]+:\\s*", "");
        tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null,
                "lesson_" + System.currentTimeMillis());
    }

    private void setPlaybackRate(float rate, SeekBar slider, TextView value) {
        playbackRate = Math.max(0.5f, Math.min(3f, Math.round(rate * 20f) / 20f));
        getSharedPreferences(RATE_PREFS, MODE_PRIVATE).edit()
                .putFloat(RATE_KEY, playbackRate).apply();
        int progress = Math.round((playbackRate - 0.5f) * 20f);
        if (slider.getProgress() != progress) slider.setProgress(progress);
        value.setText(String.format(Locale.US, "%.2f×", playbackRate));
    }

    @Override protected void onResume() {
        super.onResume();
        ListeningProgressStore.sync(this, success -> {
            if (success && currentLesson < 0 && !isFinishing()) renderList();
        });
    }

    @Override public void onBackPressed() {
        if (currentLesson >= 0) renderList();
        else super.onBackPressed();
    }

    private void shell(String title, String subtitle, Runnable back) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(CREAM);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(30), dp(22), dp(32));
        scroll.addView(content);
        setContentView(scroll);
        TextView backButton = label("←  " + (back == null ? "Trang chủ" : "Danh sách bài"), 15, GREEN, true);
        content.addView(backButton);
        backButton.setOnClickListener(v -> { if (back == null) finish(); else back.run(); });
        addSpace(20);
        content.addView(label(title, 28, INK, true));
        addSpace(5);
        content.addView(label(subtitle, 14, MUTED, false));
        addSpace(23);
    }

    private void renderList() {
        if (tts != null) tts.stop();
        currentLesson = -1;
        shell("Luyện nghe", "Nghe hội thoại, hiểu thêm từng câu.", null);
        for (int i = 0; i < LESSONS.length; i++) {
            final int index = i;
            Lesson lesson = LESSONS[i];
            LinearLayout card = card();
            card.addView(label(String.format(Locale.getDefault(), "BÀI %02d  ·  %s", i + 1, lesson.level), 12, GREEN, true));
            addInsideSpace(card, 10);
            card.addView(label(lesson.title, 19, INK, true));
            addInsideSpace(card, 6);
            card.addView(label(lesson.topic + " · " + lesson.questions.length + " câu hỏi", 13, MUTED, false));
            addInsideSpace(card, 12);
            int best = ListeningProgressStore.bestScore(this, i + 1);
            card.addView(label(best >= 0 ? "Đã hoàn thành · Đạt " + best + "/3  ✓"
                    : "Bắt đầu nghe  →", 14, GREEN, true));
            content.addView(card);
            addSpace(12);
            card.setOnClickListener(v -> renderLesson(index));
        }
    }

    private void renderLesson(int index) {
        currentLesson = index;
        Lesson lesson = LESSONS[index];
        shell(lesson.title, "Bài " + (index + 1) + "/" + LESSONS.length + "  ·  " + lesson.level + "  ·  " + lesson.topic, this::renderList);
        LinearLayout card = card();
        card.addView(label("NGHE HỘI THOẠI", 12, GREEN, true));
        addInsideSpace(card, 15);
        TextView playButton = button("▶  Phát / nghe lại");
        card.addView(playButton);
        playButton.setOnClickListener(v -> play(lesson.passage, playbackRate));
        addInsideSpace(card, 18);
        card.addView(label("Tốc độ phát", 15, INK, true));
        addInsideSpace(card, 8);
        TextView rateValue = label("", 22, GREEN, true);
        rateValue.setGravity(Gravity.CENTER);
        card.addView(rateValue);
        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        TextView slower = label("−", 26, GREEN, true);
        slower.setGravity(Gravity.CENTER);
        slower.setMinWidth(dp(40));
        controls.addView(slower);
        SeekBar slider = new SeekBar(this);
        slider.setMax(50); // 0,50× đến 3,00×, mỗi bước 0,05×.
        controls.addView(slider, new LinearLayout.LayoutParams(0, dp(48), 1));
        TextView faster = label("+", 26, GREEN, true);
        faster.setGravity(Gravity.CENTER);
        faster.setMinWidth(dp(40));
        controls.addView(faster);
        card.addView(controls);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) setPlaybackRate(0.5f + progress * 0.05f, slider, rateValue);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        slower.setOnClickListener(v -> setPlaybackRate(playbackRate - 0.25f, slider, rateValue));
        faster.setOnClickListener(v -> setPlaybackRate(playbackRate + 0.25f, slider, rateValue));
        LinearLayout presets = new LinearLayout(this);
        presets.setGravity(Gravity.CENTER);
        float[] rates = {1f, 1.25f, 1.5f, 2f, 3f};
        for (float rate : rates) {
            String rateText = rate == (int) rate ? String.valueOf((int) rate) : String.valueOf(rate);
            TextView preset = label(rateText + "×", 13, GREEN, true);
            preset.setGravity(Gravity.CENTER);
            preset.setPadding(dp(3), dp(8), dp(3), dp(8));
            presets.addView(preset, new LinearLayout.LayoutParams(0, -2, 1));
            preset.setOnClickListener(v -> setPlaybackRate(rate, slider, rateValue));
        }
        card.addView(presets);
        setPlaybackRate(playbackRate, slider, rateValue);
        addInsideSpace(card, 6);
        card.addView(label("Tốc độ mới áp dụng khi bấm phát lại.", 12, MUTED, false));
        content.addView(card);
        addSpace(12);
        content.addView(label("Nghe trước khi trả lời. Lời thoại sẽ hiện sau khi nộp bài.", 13, MUTED, false));
        addSpace(26);
        content.addView(label("Kiểm tra nghe hiểu", 22, INK, true));
        addSpace(12);
        final int[] answers = new int[lesson.questions.length];
        for (int i = 0; i < answers.length; i++) answers[i] = -1;
        for (int i = 0; i < lesson.questions.length; i++) {
            final int questionIndex = i;
            Question question = lesson.questions[i];
            LinearLayout box = card();
            box.addView(label((i + 1) + ". " + question.prompt, 16, INK, true));
            addInsideSpace(box, 10);
            TextView[] options = new TextView[question.choices.length];
            for (int j = 0; j < question.choices.length; j++) {
                final int choice = j;
                TextView option = label(question.choices[j], 15, INK, false);
                option.setPadding(dp(13), dp(11), dp(13), dp(11));
                option.setBackground(shape(0xFFF5F7F1, 12));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                params.topMargin = dp(7);
                box.addView(option, params);
                options[j] = option;
                option.setOnClickListener(v -> {
                    answers[questionIndex] = choice;
                    for (int k = 0; k < options.length; k++) {
                        options[k].setBackground(shape(k == choice ? 0xFFE4F0DE : 0xFFF5F7F1, 12));
                        options[k].setTypeface(null, k == choice ? Typeface.BOLD : Typeface.NORMAL);
                    }
                });
            }
            content.addView(box);
            addSpace(12);
        }
        TextView submit = button("Xem kết quả");
        content.addView(submit);
        submit.setOnClickListener(v -> {
            for (int answer : answers) if (answer < 0) {
                AppNotice.show(this, "Hãy trả lời đủ các câu hỏi trước nhé");
                return;
            }
            int correct = 0;
            for (int i = 0; i < answers.length; i++) if (answers[i] == lesson.questions[i].answer) correct++;
            ListeningProgressStore.record(this, index + 1, correct);
            ListeningProgressStore.sync(this, null);
            renderResult(index, correct);
        });
    }

    private SpannableString clickablePassage(String text) {
        SpannableString result = new SpannableString(text);
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            String word = matcher.group();
            int start = matcher.start();
            int end = matcher.end();
            result.setSpan(new ClickableSpan() {
                @Override public void onClick(@NonNull View widget) {
                    WordSheetFragment.newInstance(word, sentenceAt(text, start), 0, "")
                            .show(getSupportFragmentManager(), "reading_word");
                }
                @Override public void updateDrawState(@NonNull TextPaint paint) {
                    paint.setColor(GREEN);
                    paint.setUnderlineText(false);
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return result;
    }

    private String sentenceAt(String text, int position) {
        int start = text.lastIndexOf('.', Math.max(0, position - 1)) + 1;
        int end = text.indexOf('.', position);
        return text.substring(start, end < 0 ? text.length() : end + 1).trim();
    }

    private void renderResult(int index, int correct) {
        if (tts != null) tts.stop();
        Lesson lesson = LESSONS[index];
        shell("Kết quả bài nghe", lesson.title, this::renderList);
        LinearLayout card = card();
        card.addView(label(correct + "/" + lesson.questions.length + " câu đúng", 27, GREEN, true));
        addInsideSpace(card, 7);
        card.addView(label("Lời thoại: " + lesson.passage, 16, INK, false));
        addInsideSpace(card, 12);
        card.addView(label("Đã lưu trên thiết bị. Khi đăng nhập và có mạng, kết quả sẽ đồng bộ với tài khoản.", 14, MUTED, false));
        content.addView(card);
        addSpace(18);
        for (int i = 0; i < lesson.questions.length; i++) {
            Question question = lesson.questions[i];
            content.addView(label((i + 1) + ". " + question.prompt + "\nĐáp án: " + question.choices[question.answer], 15, INK, false));
            addSpace(12);
        }
        TextView retry = button("Nghe lại bài");
        content.addView(retry);
        retry.setOnClickListener(v -> renderLesson(index));
        addSpace(10);
        TextView all = label("Xem tất cả bài nghe  →", 15, GREEN, true);
        all.setGravity(Gravity.CENTER);
        content.addView(all);
        all.setOnClickListener(v -> renderList());
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(shape(Color.WHITE, 20));
        return card;
    }

    private TextView button(String text) {
        TextView button = label(text, 16, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(shape(GREEN, 15));
        button.setMinHeight(dp(52));
        return button;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private void addSpace(int height) {
        View gap = new View(this);
        content.addView(gap, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void addInsideSpace(LinearLayout parent, int height) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height)));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

