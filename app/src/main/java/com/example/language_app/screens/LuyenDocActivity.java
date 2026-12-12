package com.example.language_app.screens;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.AppNotice;
import com.example.language_app.data.ReadingProgressStore;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Các bài đọc và câu hỏi được đóng gói trong ứng dụng để học khi ngoại tuyến. */
public class LuyenDocActivity extends AppCompatActivity {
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
        new Lesson("A Morning Routine", "Cuộc sống hằng ngày", "Dễ",
                "Every morning, Anna wakes up at six thirty. She opens the window and drinks a glass of water. Then she makes breakfast with her brother. They usually eat eggs and bread. Anna walks to school because it is near her home. On the way, she listens to birds and says hello to her neighbors. She likes starting the day slowly and happily.",
                new Question("What time does Anna wake up?", 1, "Six o'clock", "Six thirty", "Seven o'clock"),
                new Question("How does Anna get to school?", 0, "She walks", "She takes the bus", "She rides a bike"),
                new Question("Who makes breakfast with Anna?", 2, "Her friend", "Her mother", "Her brother")),
        new Lesson("The Small Garden", "Thiên nhiên", "Dễ",
                "Tom has a small garden behind his house. He grows tomatoes, flowers, and a lemon tree. Every afternoon, he waters the plants after school. His grandmother teaches him how to care for them. One day, Tom finds a butterfly on a yellow flower. He takes a photo but does not touch it. He wants the garden to be a safe home for small animals.",
                new Question("Where is the garden?", 1, "In front of the school", "Behind Tom's house", "In the park"),
                new Question("Who teaches Tom to care for the plants?", 0, "His grandmother", "His teacher", "His friend"),
                new Question("What does Tom do when he sees the butterfly?", 2, "He catches it", "He feeds it", "He takes a photo")),
        new Lesson("A Visit to the Library", "Học tập", "Trung bình",
                "On Saturday, Maya visits the town library to find a book about the ocean. The librarian shows her a shelf of science books. Maya chooses one with colorful pictures of coral reefs. She reads for an hour and writes down three new facts. Before leaving, she borrows the book so she can share it with her younger sister. At home, they plan to draw the animals they learned about.",
                new Question("What topic does Maya want a book about?", 0, "The ocean", "Mountains", "Space"),
                new Question("How many new facts does Maya write down?", 2, "One", "Two", "Three"),
                new Question("Who does Maya share the book with?", 1, "Her classmate", "Her younger sister", "The librarian")),
        new Lesson("The Lost Wallet", "Giúp đỡ người khác", "Trung bình",
                "Daniel was walking to the bus stop when he noticed a wallet on the sidewalk. There was a student card inside, but no phone number. He took the wallet to the information desk at a nearby station. An employee contacted the school on the card. Later that day, the owner came to collect it. She thanked Daniel because the wallet held a photograph of her family. Daniel felt glad that he had taken a few minutes to help.",
                new Question("Where does Daniel find the wallet?", 2, "On the bus", "At school", "On the sidewalk"),
                new Question("Where does Daniel take the wallet?", 0, "The information desk", "A store", "A friend's house"),
                new Question("What in the wallet matters to its owner?", 1, "A train ticket", "A family photograph", "A key")),
        new Lesson("Learning a New Skill", "Phát triển bản thân", "Khó",
                "Linh wanted to learn how to cook, but her first meals did not turn out well. Instead of giving up, she chose one simple recipe and practiced it every weekend. She wrote down what worked and changed one thing at a time. After a month, she could make dinner for her family without looking at the instructions. Linh realized that progress often comes from small, repeated efforts rather than one perfect attempt.",
                new Question("How often does Linh practice cooking?", 1, "Every day", "Every weekend", "Every month"),
                new Question("How many things does Linh change at a time?", 0, "One thing", "Everything", "Nothing"),
                new Question("What is the main idea of the passage?", 2, "Cooking is very easy", "You must get it right the first time", "Progress comes from regular practice")),
        new Lesson("A Cleaner Neighborhood", "Môi trường", "Khó",
                "A group of neighbors noticed that the park near their homes had too much litter. They organized a cleanup on Sunday morning and invited everyone to join. Some people collected plastic bottles while others planted new flowers. The children made signs asking visitors to use the bins. By the afternoon, the park looked brighter. The group decided to meet once a month because keeping a place clean requires regular care, not just a single event.",
                new Question("When do the neighbors clean the park?", 0, "Sunday morning", "Saturday afternoon", "Monday morning"),
                new Question("What do the children do?", 2, "Plant trees", "Paint benches", "Make signs asking people to use the bins"),
                new Question("Why will the group meet every month?", 1, "To sell flowers", "To care for the park regularly", "To hold a party"))
    };

    private LinearLayout content;
    private int currentLesson = -1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        renderList();
    }

    @Override protected void onResume() {
        super.onResume();
        ReadingProgressStore.sync(this, success -> {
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
        currentLesson = -1;
        shell("Luyện đọc", "Đọc mỗi ngày, hiểu thêm từng câu.", null);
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
            int best = ReadingProgressStore.bestScore(this, i + 1);
            card.addView(label(best >= 0 ? "Đã hoàn thành · Đạt " + best + "/3  ✓"
                    : "Bắt đầu đọc  →", 14, GREEN, true));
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
        card.addView(label("ĐOẠN VĂN", 12, GREEN, true));
        addInsideSpace(card, 15);
        TextView passage = label("", 17, INK, false);
        passage.setLineSpacing(dp(7), 1f);
        passage.setText(clickablePassage(lesson.passage));
        passage.setMovementMethod(LinkMovementMethod.getInstance());
        passage.setHighlightColor(Color.TRANSPARENT);
        card.addView(passage);
        content.addView(card);
        addSpace(12);
        content.addView(label("Chạm vào một từ để tra nghĩa hoặc lưu vào bộ thẻ.", 13, MUTED, false));
        addSpace(26);
        content.addView(label("Kiểm tra đọc hiểu", 22, INK, true));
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
            ReadingProgressStore.record(this, index + 1, correct);
            ReadingProgressStore.sync(this, null);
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
        Lesson lesson = LESSONS[index];
        shell("Kết quả bài đọc", lesson.title, this::renderList);
        LinearLayout card = card();
        card.addView(label(correct + "/" + lesson.questions.length + " câu đúng", 27, GREEN, true));
        addInsideSpace(card, 7);
        card.addView(label("Đã lưu trên thiết bị. Khi đăng nhập và có mạng, kết quả sẽ đồng bộ với tài khoản.", 14, MUTED, false));
        content.addView(card);
        addSpace(18);
        for (int i = 0; i < lesson.questions.length; i++) {
            Question question = lesson.questions[i];
            content.addView(label((i + 1) + ". " + question.prompt + "\nĐáp án: " + question.choices[question.answer], 15, INK, false));
            addSpace(12);
        }
        TextView retry = button("Đọc lại bài");
        content.addView(retry);
        retry.setOnClickListener(v -> renderLesson(index));
        addSpace(10);
        TextView all = label("Xem tất cả bài đọc  →", 15, GREEN, true);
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
