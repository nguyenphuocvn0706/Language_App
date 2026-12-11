package com.example.language_app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.DeckStore;
import com.example.language_app.AuthApi;
import com.example.language_app.AppNotice;
import com.example.language_app.R;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.GuestStudyProgress;
import com.example.language_app.data.SavedWord;
import com.example.language_app.data.StudyStatsStore;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.example.language_app.utils.SrsScheduler;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ôn Thẻ Mặt Nghĩa (Meaning Flashcard Back) Activity.
 *
 * <p>Hiển thị nghĩa, định nghĩa, ví dụ, hỗ trợ nghe phát âm ngoại tuyến ({@link TextToSpeech})
 * và lưu kết quả đánh giá SRS (Đang học / Đã nhớ / Đã vững) cùng thời gian học hằng ngày.
 */
public class OnTheMatNghia extends BaseActivity {

    private final ArrayList<String> sessionCardIds = new ArrayList<>();
    private final ArrayList<String> requeuedIds = new ArrayList<>();
    private DeckStore.Deck deck;
    private SavedWord currentCard;
    private String deckId;
    private int index;
    private boolean practiceAll;
    private long cardStartMs;

    private TextToSpeech tts;
    private boolean ttsReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_the_mat_nghia);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        if (!loadSession()) return;
        initTts();
        bindCard();
        setupAllButtons();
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

    private boolean loadSession() {
        Intent intent = getIntent();
        deckId = intent == null ? null : intent.getStringExtra(OnTheMatTu.EXTRA_DECK_ID);
        index = intent == null ? 0 : intent.getIntExtra(OnTheMatTu.EXTRA_INDEX, 0);
        practiceAll = intent != null && intent.getBooleanExtra(OnTheMatTu.EXTRA_PRACTICE_ALL, false);
        cardStartMs = intent == null ? System.currentTimeMillis()
                : intent.getLongExtra(OnTheMatTu.EXTRA_CARD_START_MS, System.currentTimeMillis());

        ArrayList<String> passedRequeued = intent == null
                ? null : intent.getStringArrayListExtra(OnTheMatTu.EXTRA_REQUEUED_IDS);
        if (passedRequeued != null) {
            requeuedIds.addAll(passedRequeued);
        }

        deck = findDeck(deckId);
        if (deck == null) {
            Toast.makeText(this, "Không tìm thấy bộ thẻ", Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }

        LocalCardRepository repo = new LocalCardRepository(this);
        List<SavedWord> allActive = repo.activeCards(deckId);
        if (allActive.isEmpty()) {
            Toast.makeText(this, "Bộ thẻ chưa có từ để ôn", Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }

        Map<String, SavedWord> byId = new HashMap<>();
        for (SavedWord card : allActive) {
            byId.put(card.id, card);
        }

        ArrayList<String> passedIds = intent == null
                ? null : intent.getStringArrayListExtra(OnTheMatTu.EXTRA_CARD_IDS);
        if (passedIds != null && !passedIds.isEmpty()) {
            for (String id : passedIds) {
                if (byId.containsKey(id)) {
                    sessionCardIds.add(id);
                }
            }
        } else {
            for (SavedWord card : allActive) {
                sessionCardIds.add(card.id);
            }
        }

        if (sessionCardIds.isEmpty()) {
            finish();
            return false;
        }

        index = Math.max(0, Math.min(index, sessionCardIds.size() - 1));
        currentCard = byId.get(sessionCardIds.get(index));
        if (currentCard == null) {
            finish();
            return false;
        }
        return true;
    }

    private DeckStore.Deck findDeck(String id) {
        if (id == null) return null;
        for (DeckStore.Deck candidate : DeckStore.load(this)) {
            if (id.equals(candidate.id)) return candidate;
        }
        return null;
    }

    private void bindCard() {
        long now = System.currentTimeMillis();

        ((TextView) findViewById(R.id.rlfymn9u817q)).setText(deck.name);
        ((TextView) findViewById(R.id.rdehnbwbnz1)).setText(
                (practiceAll ? "Luyện tập thêm · " : "Phiên ôn tập · ")
                        + sessionCardIds.size() + " thẻ");
        ((TextView) findViewById(R.id.ryt3jdvwai4))
                .setText("Thẻ " + (index + 1) + " / " + sessionCardIds.size());
        ((TextView) findViewById(R.id.rhw2qwmwp0gh))
                .setText("Đánh giá để cập nhật lịch ôn tập SRS");

        ((TextView) findViewById(R.id.rmjgzg3xlprt))
                .setText("Đã lưu " + formatDate(currentCard.createdAt));
        ((TextView) findViewById(R.id.rf8dbi8nbxo8)).setText(currentCard.word);

        TextView phonetic = findViewById(R.id.rfzlk1scy8);
        if (currentCard.phonetic == null || currentCard.phonetic.trim().isEmpty()) {
            phonetic.setVisibility(View.GONE);
        } else {
            phonetic.setVisibility(View.VISIBLE);
            phonetic.setText(currentCard.phonetic);
        }

        TextView meaning = findViewById(R.id.riid24lvhxja);
        String meaningText = firstNonEmpty(currentCard.meaningVi, currentCard.definitionEn);
        meaning.setText(meaningText.isEmpty() ? "Chưa có nghĩa" : meaningText);

        TextView definition = findViewById(R.id.r4ur0aa84adf);
        if (currentCard.definitionEn == null || currentCard.definitionEn.trim().isEmpty()) {
            definition.setVisibility(View.GONE);
        } else {
            definition.setVisibility(View.VISIBLE);
            definition.setText(currentCard.definitionEn);
        }

        TextView example = findViewById(R.id.rw7b41g2fw19);
        String exampleText = firstNonEmpty(currentCard.exampleEn, currentCard.sentence);
        if (exampleText.isEmpty()) {
            example.setVisibility(View.GONE);
        } else {
            example.setVisibility(View.VISIBLE);
            example.setText(exampleText);
        }

        TextView exampleVi = findViewById(R.id.rzbj97s60p4);
        if (currentCard.exampleVi == null || currentCard.exampleVi.trim().isEmpty()) {
            exampleVi.setVisibility(View.GONE);
        } else {
            exampleVi.setVisibility(View.VISIBLE);
            exampleVi.setText(currentCard.exampleVi);
        }

        // Bật lại hàng nghe phát âm (TextToSpeech ngoại tuyến).
        View audioRow = findViewById(R.id.r2ae3n9t8css);
        audioRow.setVisibility(View.VISIBLE);
        audioRow.setClickable(true);
        audioRow.setFocusable(true);
        TextView audioLabel = findViewById(R.id.rkr8usfr7jgo);
        audioLabel.setText(exampleText.isEmpty() ? "Nghe phát âm từ" : "Nghe từ & câu ví dụ");

        // Cập nhật gợi ý khoảng thời gian ôn lại trên 3 nút đánh giá.
        ((TextView) findViewById(R.id.rz4p4hzgft6k)).setText(
                SrsScheduler.nextIntervalLabel(currentCard, SrsScheduler.Rating.LEARNING, now));
        ((TextView) findViewById(R.id.rb9xvi37agq)).setText(
                SrsScheduler.nextIntervalLabel(currentCard, SrsScheduler.Rating.REMEMBERED, now));
        ((TextView) findViewById(R.id.rcvjycymzpku)).setText(
                SrsScheduler.nextIntervalLabel(currentCard, SrsScheduler.Rating.MASTERED, now));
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
        });
    }

    private void speakWordAndExample() {
        if (currentCard == null) return;
        if (!ttsReady || tts == null) {
            Toast.makeText(this, "Thiết bị chưa sẵn sàng phát âm tiếng Anh",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String exampleText = firstNonEmpty(currentCard.exampleEn, currentCard.sentence);
        tts.speak(currentCard.word, TextToSpeech.QUEUE_FLUSH, null,
                "card_word_" + System.currentTimeMillis());
        if (!exampleText.isEmpty()) {
            tts.playSilentUtterance(350, TextToSpeech.QUEUE_ADD, "card_pause");
            tts.speak(exampleText, TextToSpeech.QUEUE_ADD, null,
                    "card_ex_" + System.currentTimeMillis());
        }
    }

    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.rg3p3ao63bkt,
                R.id.r6p8w0xnxz36,
                R.id.rlh8yr64sfeo,
                R.id.rnid9aoq14p,
                R.id.r3v0264o9y1l,
                R.id.rls202u873so,
                R.id.rt5q5wrnald,
                R.id.rscej497tln
        };
        int[] drawables = {
                R.drawable.figma_pu5zm7vl,
                R.drawable.figma_0obdhwku,
                R.drawable.figma_bsbirqbo,
                R.drawable.figma_1ykuuolw,
                R.drawable.figma_mftubqgt,
                R.drawable.figma_ks5vqsly,
                R.drawable.figma_n82plnwh,
                R.drawable.figma_rsl9gt2t
        };

        for (int i = 0; i < imageViewIds.length; i++) {
            ImageView imageView = findViewById(imageViewIds[i]);
            ImageLoaderUtil.loadImage(this, drawables[i], imageView);
        }
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.r6p8w0xnxz36, this::finish);
        buttonConfigs.put(R.id.r2ae3n9t8css, this::speakWordAndExample);
        buttonConfigs.put(R.id.rnryavf1owq8, this::speakWordAndExample);
        buttonConfigs.put(R.id.rd87ztt03w3u, () -> rateAndAdvance(SrsScheduler.Rating.LEARNING));
        buttonConfigs.put(R.id.rb89yuw0am4n, () -> rateAndAdvance(SrsScheduler.Rating.REMEMBERED));
        buttonConfigs.put(R.id.rafc62n5ga2l, () -> rateAndAdvance(SrsScheduler.Rating.MASTERED));

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void rateAndAdvance(SrsScheduler.Rating rating) {
        long now = System.currentTimeMillis();
        new LocalCardRepository(this).recordReview(currentCard.id, rating, now);

        int elapsedSec = (int) Math.max(5L, Math.min(120L, (now - cardStartMs) / 1000L));
        StudyStatsStore.addStudySeconds(this, elapsedSec);
        String apiRating = rating == SrsScheduler.Rating.MASTERED ? "mastered" : "learning";
        String token = getSharedPreferences("auth", MODE_PRIVATE).getString("token", "");
        if (token == null || token.isEmpty()) {
            GuestStudyProgress.record(this, deckId, currentCard.word, apiRating, elapsedSec);
        } else {
            try {
                JSONObject body = new JSONObject();
                body.put("deckId", deckId);
                body.put("word", currentCard.word);
                body.put("rating", apiRating);
                body.put("durationSeconds", elapsedSec);
                AuthApi.authenticated(this, "POST", "/api/study/reviews", body,
                        (status, response) -> {
                            if (status < 200 || status >= 300)
                                Log.w("StudyReview", "Could not save review: " + status);
                        });
            } catch (Exception error) {
                Log.w("StudyReview", "Could not prepare review", error);
            }
        }

        // Nếu đánh giá "Đang học", lặp lại thẻ một lần vào cuối phiên để củng cố ngay.
        if (rating == SrsScheduler.Rating.LEARNING && !requeuedIds.contains(currentCard.id)) {
            requeuedIds.add(currentCard.id);
            sessionCardIds.add(currentCard.id);
        }

        if (index + 1 < sessionCardIds.size()) {
            Intent intent = new Intent(this, OnTheMatTu.class);
            intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, deckId);
            intent.putExtra(OnTheMatTu.EXTRA_INDEX, index + 1);
            intent.putStringArrayListExtra(OnTheMatTu.EXTRA_CARD_IDS, sessionCardIds);
            intent.putStringArrayListExtra(OnTheMatTu.EXTRA_REQUEUED_IDS, requeuedIds);
            intent.putExtra(OnTheMatTu.EXTRA_PRACTICE_ALL, practiceAll);
            startActivity(intent);
        } else {
            AppNotice.showNext(this, "Đã hoàn thành phiên ôn tập!");
        }
        finish();
    }

    private static String firstNonEmpty(String first, String second) {
        if (first != null && !first.trim().isEmpty()) return first.trim();
        return second == null ? "" : second.trim();
    }

    private static String formatDate(long millis) {
        if (millis <= 0L) return "gần đây";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }
}
