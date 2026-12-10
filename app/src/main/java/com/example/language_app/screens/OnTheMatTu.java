package com.example.language_app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.DeckStore;
import com.example.language_app.R;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ôn Thẻ Mặt Từ (Word Flashcard Front) Activity.
 *
 * <p>Ưu tiên ôn các thẻ đã đến hạn theo SRS ({@link LocalCardRepository#dueCards}). Nếu tất
 * cả thẻ trong bộ đã ôn xong hôm nay, tự động mở chế độ luyện tập thêm toàn bộ bộ thẻ.
 */
public class OnTheMatTu extends BaseActivity {

    public static final String EXTRA_DECK_ID = "com.example.language_app.extra.DECK_ID";
    public static final String EXTRA_INDEX = "com.example.language_app.extra.CARD_INDEX";
    public static final String EXTRA_CARD_IDS = "com.example.language_app.extra.CARD_IDS";
    public static final String EXTRA_REQUEUED_IDS = "com.example.language_app.extra.REQUEUED_IDS";
    public static final String EXTRA_PRACTICE_ALL = "com.example.language_app.extra.PRACTICE_ALL";
    public static final String EXTRA_CARD_START_MS = "com.example.language_app.extra.CARD_START_MS";

    private final ArrayList<String> sessionCardIds = new ArrayList<>();
    private final ArrayList<String> requeuedIds = new ArrayList<>();
    private DeckStore.Deck deck;
    private SavedWord currentCard;
    private String deckId;
    private int index;
    private boolean practiceAll;
    private long cardShownAtMs;

    private TextToSpeech tts;
    private boolean ttsReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_the_mat_tu);
    }

    @Override
    protected void setupUI() {
        cardShownAtMs = System.currentTimeMillis();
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
        deckId = intent == null ? null : intent.getStringExtra(EXTRA_DECK_ID);
        index = intent == null ? 0 : intent.getIntExtra(EXTRA_INDEX, 0);
        practiceAll = intent != null && intent.getBooleanExtra(EXTRA_PRACTICE_ALL, false);

        ArrayList<String> passedRequeued = intent == null
                ? null : intent.getStringArrayListExtra(EXTRA_REQUEUED_IDS);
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
                ? null : intent.getStringArrayListExtra(EXTRA_CARD_IDS);
        if (passedIds != null && !passedIds.isEmpty()) {
            for (String id : passedIds) {
                if (byId.containsKey(id)) {
                    sessionCardIds.add(id);
                }
            }
        } else {
            List<SavedWord> due = repo.dueCards(deckId, System.currentTimeMillis());
            List<SavedWord> source = due.isEmpty() ? allActive : due;
            practiceAll = due.isEmpty();
            for (SavedWord card : source) {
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
        ((TextView) findViewById(R.id.ril6dkmz9hi)).setText(deck.name);
        ((TextView) findViewById(R.id.rku96ouqikih)).setText(
                (practiceAll ? "Luyện tập thêm · " : "Phiên ôn tập · ")
                        + sessionCardIds.size() + " thẻ");
        ((TextView) findViewById(R.id.rse7y2lnxli))
                .setText("Thẻ " + (index + 1) + " / " + sessionCardIds.size());

        int remaining = sessionCardIds.size() - index - 1;
        ((TextView) findViewById(R.id.r11odqpgw80n)).setText(
                remaining == 0 ? "Thẻ cuối cùng · Cố lên!" : "Còn " + remaining + " từ · Cứ tiếp tục!");

        ((TextView) findViewById(R.id.rzjxp7z56xse))
                .setText(stateLabel(currentCard) + " · " + formatDate(currentCard.createdAt));
        ((TextView) findViewById(R.id.r3r90v1gzgc7)).setText(currentCard.word);

        TextView phonetic = findViewById(R.id.rt16e3tlyzvl);
        if (currentCard.phonetic == null || currentCard.phonetic.trim().isEmpty()) {
            phonetic.setVisibility(View.GONE);
        } else {
            phonetic.setVisibility(View.VISIBLE);
            phonetic.setText(currentCard.phonetic);
        }
    }

    private static String stateLabel(SavedWord card) {
        if (card.srsState == SavedWord.STATE_MASTERED) return "Đã vững";
        if (card.srsState == SavedWord.STATE_REMEMBERED) return "Đã nhớ";
        return "Đang học";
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

    private void speakCurrentWord() {
        if (currentCard == null || !ttsReady || tts == null) return;
        tts.speak(currentCard.word, TextToSpeech.QUEUE_FLUSH, null,
                "card_front_" + System.currentTimeMillis());
    }

    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.r65k4koeayab,
                R.id.rled6vjydzw8,
                R.id.r5uzbubwet4p,
                R.id.rofhchvrk8e9,
                R.id.r15jqpds5guu,
                R.id.rwcxb0ybph7m,
                R.id.rgxkf8jkpj4n
        };
        int[] drawables = {
                R.drawable.figma_vw11pb6j,
                R.drawable.figma_zxc4rrmg,
                R.drawable.figma_8lrqwwl0,
                R.drawable.figma_65eyy3jr,
                R.drawable.figma_eihmdgd3,
                R.drawable.figma_vrcv8d0d,
                R.drawable.figma_bpj7pz1k
        };

        for (int i = 0; i < imageViewIds.length; i++) {
            ImageView imageView = findViewById(imageViewIds[i]);
            ImageLoaderUtil.loadImage(this, drawables[i], imageView);
        }
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rled6vjydzw8, this::finish);
        buttonConfigs.put(R.id.rzaypz371qv, this::speakCurrentWord);
        buttonConfigs.put(R.id.r3r90v1gzgc7, this::speakCurrentWord);
        buttonConfigs.put(R.id.ruljyxhlpoi, this::openMeaning);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void openMeaning() {
        logLifecycle("Flipping card to meaning side");
        Intent intent = new Intent(this, OnTheMatNghia.class);
        intent.putExtra(EXTRA_DECK_ID, deckId);
        intent.putExtra(EXTRA_INDEX, index);
        intent.putStringArrayListExtra(EXTRA_CARD_IDS, sessionCardIds);
        intent.putStringArrayListExtra(EXTRA_REQUEUED_IDS, requeuedIds);
        intent.putExtra(EXTRA_PRACTICE_ALL, practiceAll);
        intent.putExtra(EXTRA_CARD_START_MS, cardShownAtMs);
        startActivity(intent);
        finish();
    }

    private static String formatDate(long millis) {
        if (millis <= 0L) return "gần đây";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }
}
