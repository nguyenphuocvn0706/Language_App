package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.R;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.data.StudyStatsStore;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.SrsScheduler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Luyện Nghe (Listening Practice) Activity.
 *
 * <p>Phát âm ngoại tuyến ({@link TextToSpeech}) các từ vựng đã lưu trên máy để người học
 * chọn nghĩa tiếng Việt đúng (hoặc tự lật kiểm tra khi chưa đủ 4 từ), đồng thời cập nhật
 * tiến độ SRS và thời gian học hằng ngày.
 */
public class LuyenNgheActivity extends BaseActivity {

    private static final int MAX_SESSION_CARDS = 12;

    private final List<SavedWord> pool = new ArrayList<>();
    private final List<SavedWord> session = new ArrayList<>();
    private LocalCardRepository repository;
    private TextToSpeech tts;
    private boolean ttsReady;

    private TextView progressView;
    private TextView scoreView;
    private View emptyView;
    private View contentView;
    private TextView wordRevealView;
    private TextView phoneticView;
    private TextView hintButton;
    private LinearLayout choicesContainer;
    private TextView feedbackView;
    private TextView nextButton;

    private int index;
    private int correctCount;
    private boolean answered;
    private long questionStartMs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_luyen_nghe);
    }

    @Override
    protected void setupUI() {
        repository = new LocalCardRepository(this);
        progressView = findViewById(R.id.listen_progress);
        scoreView = findViewById(R.id.listen_score);
        emptyView = findViewById(R.id.listen_empty);
        contentView = findViewById(R.id.listen_content);
        wordRevealView = findViewById(R.id.listen_word_reveal);
        phoneticView = findViewById(R.id.listen_phonetic);
        hintButton = findViewById(R.id.listen_hint_button);
        choicesContainer = findViewById(R.id.listen_choices_container);
        feedbackView = findViewById(R.id.listen_feedback);
        nextButton = findViewById(R.id.listen_next_button);

        findViewById(R.id.listen_back).setOnClickListener(v -> finish());
        findViewById(R.id.listen_empty_scan).setOnClickListener(v -> {
            startActivity(new Intent(this, NhanDienVanBan.class));
            finish();
        });
        findViewById(R.id.listen_play_button).setOnClickListener(v -> speakCurrent(1.0f));
        findViewById(R.id.listen_slow_button).setOnClickListener(v -> speakCurrent(0.75f));
        hintButton.setOnClickListener(v -> revealWord());
        nextButton.setOnClickListener(v -> advance());

        loadCards();
        initTts();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        super.onDestroy();
    }

    private void loadCards() {
        List<SavedWord> all = repository.activeCards(null);
        pool.clear();
        for (SavedWord card : all) {
            if (card.word != null && !card.word.trim().isEmpty()
                    && !displayMeaning(card).isEmpty()) {
                pool.add(card);
            }
        }
        if (pool.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            contentView.setVisibility(View.GONE);
            scoreView.setText("0 / 0");
            return;
        }

        emptyView.setVisibility(View.GONE);
        contentView.setVisibility(View.VISIBLE);

        session.clear();
        session.addAll(pool);
        Collections.shuffle(session);
        if (session.size() > MAX_SESSION_CARDS) {
            session.subList(MAX_SESSION_CARDS, session.size()).clear();
        }
        index = 0;
        correctCount = 0;
        bindQuestion();
    }

    private void bindQuestion() {
        answered = false;
        questionStartMs = System.currentTimeMillis();
        SavedWord current = session.get(index);

        progressView.setText("Câu " + (index + 1) + " / " + session.size() + " · Nghe và chọn nghĩa");
        scoreView.setText(correctCount + " / " + index);
        wordRevealView.setText("Nhấn loa để nghe");
        phoneticView.setVisibility(View.GONE);
        hintButton.setVisibility(View.VISIBLE);
        feedbackView.setVisibility(View.GONE);
        nextButton.setVisibility(View.GONE);

        List<String> choices = buildChoices(current);
        choicesContainer.removeAllViews();

        if (choices.size() >= 2) {
            String correctMeaning = displayMeaning(current);
            for (String choice : choices) {
                TextView btn = buildChoiceView(choice);
                btn.setOnClickListener(v -> onChoiceSelected(btn, choice, correctMeaning, current));
                choicesContainer.addView(btn);
            }
        } else {
            // Chỉ có 1 từ đã lưu -> chế độ lật xem đáp án.
            TextView reveal = buildChoiceView("Hiện nghĩa: " + displayMeaning(current));
            reveal.setOnClickListener(v -> {
                if (answered) return;
                answered = true;
                revealWord();
                recordResult(current, true);
                feedbackView.setVisibility(View.VISIBLE);
                feedbackView.setTextColor(Color.parseColor("#347454"));
                feedbackView.setText(current.word + " — " + displayMeaning(current));
                showNextButton();
            });
            choicesContainer.addView(reveal);
        }

        if (ttsReady) {
            speakCurrent(1.0f);
        }
    }

    private List<String> buildChoices(SavedWord target) {
        String correct = displayMeaning(target);
        Set<String> distractors = new LinkedHashSet<>();
        List<SavedWord> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
        for (SavedWord candidate : shuffled) {
            String m = displayMeaning(candidate);
            if (!m.isEmpty() && !m.equalsIgnoreCase(correct)) {
                distractors.add(m);
                if (distractors.size() >= 3) break;
            }
        }
        List<String> choices = new ArrayList<>();
        choices.add(correct);
        choices.addAll(distractors);
        Collections.shuffle(choices);
        return choices;
    }

    private TextView buildChoiceView(String text) {
        TextView btn = new TextView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        btn.setLayoutParams(params);
        btn.setBackgroundResource(R.drawable.se3e7ddsw1cr12bffffff);
        btn.setPadding(dp(16), dp(15), dp(16), dp(15));
        btn.setText(text);
        btn.setTextColor(Color.parseColor("#233D32"));
        btn.setTextSize(15f);
        btn.setClickable(true);
        btn.setFocusable(true);
        return btn;
    }

    private void onChoiceSelected(TextView clicked, String picked, String correct, SavedWord card) {
        if (answered) return;
        answered = true;
        revealWord();

        boolean isCorrect = picked.equalsIgnoreCase(correct);
        if (isCorrect) {
            correctCount++;
            clicked.setBackgroundResource(R.drawable.cr12be8f0df);
            clicked.setTextColor(Color.parseColor("#347454"));
            feedbackView.setTextColor(Color.parseColor("#347454"));
            feedbackView.setText("Chính xác! " + card.word + " = " + correct);
        } else {
            clicked.setBackgroundResource(R.drawable.cr12bf0ebdd);
            clicked.setTextColor(Color.parseColor("#B15C4B"));
            // Tô sáng đáp án đúng.
            for (int i = 0; i < choicesContainer.getChildCount(); i++) {
                View child = choicesContainer.getChildAt(i);
                if (child instanceof TextView
                        && correct.equalsIgnoreCase(((TextView) child).getText().toString())) {
                    child.setBackgroundResource(R.drawable.cr12be8f0df);
                    ((TextView) child).setTextColor(Color.parseColor("#347454"));
                }
            }
            feedbackView.setTextColor(Color.parseColor("#B15C4B"));
            feedbackView.setText("Đáp án đúng: " + card.word + " = " + correct);
        }
        feedbackView.setVisibility(View.VISIBLE);
        recordResult(card, isCorrect);
        scoreView.setText(correctCount + " / " + (index + 1));
        showNextButton();
    }

    private void recordResult(SavedWord card, boolean isCorrect) {
        long now = System.currentTimeMillis();
        repository.recordReview(card.id,
                isCorrect ? SrsScheduler.Rating.REMEMBERED : SrsScheduler.Rating.LEARNING, now);
        int elapsed = (int) Math.max(5L, Math.min(90L, (now - questionStartMs) / 1000L));
        StudyStatsStore.addStudySeconds(this, elapsed);
    }

    private void revealWord() {
        if (index < 0 || index >= session.size()) return;
        SavedWord current = session.get(index);
        wordRevealView.setText(current.word);
        if (current.phonetic != null && !current.phonetic.trim().isEmpty()) {
            phoneticView.setVisibility(View.VISIBLE);
            phoneticView.setText(current.phonetic);
        }
        hintButton.setVisibility(View.GONE);
    }

    private void showNextButton() {
        nextButton.setVisibility(View.VISIBLE);
        nextButton.setText(index + 1 < session.size() ? "Câu tiếp theo" : "Hoàn thành phiên nghe");
    }

    private void advance() {
        if (index + 1 < session.size()) {
            index++;
            bindQuestion();
        } else {
            Toast.makeText(this,
                    "Hoàn thành luyện nghe: đúng " + correctCount + " / " + session.size() + " từ!",
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void initTts() {
        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || tts == null) {
                ttsReady = false;
                return;
            }
            int res = tts.setLanguage(Locale.US);
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                res = tts.setLanguage(Locale.ENGLISH);
            }
            ttsReady = res != TextToSpeech.LANG_MISSING_DATA
                    && res != TextToSpeech.LANG_NOT_SUPPORTED;
            if (ttsReady && !session.isEmpty()) {
                runOnUiThread(() -> speakCurrent(1.0f));
            }
        });
    }

    private void speakCurrent(float speechRate) {
        if (session.isEmpty() || index >= session.size()) return;
        if (!ttsReady || tts == null) {
            Toast.makeText(this, "Thiết bị chưa sẵn sàng phát âm tiếng Anh",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        SavedWord current = session.get(index);
        tts.setSpeechRate(speechRate);
        tts.speak(current.word, TextToSpeech.QUEUE_FLUSH, null,
                "listen_" + System.currentTimeMillis());
    }

    private static String displayMeaning(SavedWord card) {
        if (card.meaningVi != null && !card.meaningVi.trim().isEmpty()) {
            return card.meaningVi.trim();
        }
        return card.definitionEn == null ? "" : card.definitionEn.trim();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
