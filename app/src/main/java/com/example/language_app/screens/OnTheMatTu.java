package com.example.language_app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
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
 * Ôn Thể Mát Từ (Word Flashcard) Activity
 * Displays the front of a flashcard built from the words saved in a deck.
 */
public class OnTheMatTu extends BaseActivity {

    public static final String EXTRA_DECK_ID = "com.example.language_app.extra.DECK_ID";
    public static final String EXTRA_INDEX = "com.example.language_app.extra.CARD_INDEX";
    public static final String EXTRA_STARTED_AT = "com.example.language_app.extra.CARD_STARTED_AT";

    private final List<SavedWord> cards = new ArrayList<>();
    private DeckStore.Deck deck;
    private String deckId;
    private int index;
    private long startedAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_the_mat_tu);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        if (!loadCards()) return;
        bindCard();
        setupAllButtons();
    }

    /** Đọc bộ thẻ và thẻ hiện tại; đóng màn nếu không có dữ liệu. */
    private boolean loadCards() {
        Intent intent = getIntent();
        deckId = intent == null ? null : intent.getStringExtra(EXTRA_DECK_ID);
        index = intent == null ? 0 : intent.getIntExtra(EXTRA_INDEX, 0);
        startedAt = SystemClock.elapsedRealtime();

        deck = findDeck(deckId);
        if (deck == null) {
            Toast.makeText(this, "Không tìm thấy bộ thẻ", Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }

        cards.addAll(new LocalCardRepository(this).activeCards(deckId));
        if (cards.isEmpty()) {
            Toast.makeText(this, "Bộ thẻ chưa có từ để ôn", Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }

        index = Math.max(0, Math.min(index, cards.size() - 1));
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
        SavedWord card = cards.get(index);

        ((TextView) findViewById(R.id.ril6dkmz9hi)).setText(deck.name);
        ((TextView) findViewById(R.id.rku96ouqikih))
                .setText("Phiên ôn tập · " + cards.size() + " từ");
        ((TextView) findViewById(R.id.rse7y2lnxli))
                .setText("Thẻ " + (index + 1) + " / " + cards.size());

        int remaining = cards.size() - index - 1;
        ((TextView) findViewById(R.id.r11odqpgw80n)).setText(
                remaining == 0 ? "Thẻ cuối cùng · Cố lên!" : "Còn " + remaining + " từ · Cứ tiếp tục!");

        ((TextView) findViewById(R.id.rzjxp7z56xse))
                .setText("Đã lưu " + formatDate(card.createdAt));
        ((TextView) findViewById(R.id.r3r90v1gzgc7)).setText(card.word);

        TextView phonetic = findViewById(R.id.rt16e3tlyzvl);
        if (card.phonetic == null || card.phonetic.trim().isEmpty()) {
            phonetic.setVisibility(android.view.View.GONE);
        } else {
            phonetic.setVisibility(android.view.View.VISIBLE);
            phonetic.setText(card.phonetic);
        }
    }

    /**
     * Load all flashcard images.
     */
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

    /**
     * Setup all action buttons.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rled6vjydzw8, this::finish);
        buttonConfigs.put(R.id.rzaypz371qv, () -> onButtonPressed("Card category"));
        buttonConfigs.put(R.id.ruljyxhlpoi, this::openMeaning);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void openMeaning() {
        logLifecycle("Flipping card to meaning side");
        Intent intent = new Intent(this, OnTheMatNghia.class);
        intent.putExtra(EXTRA_DECK_ID, deckId);
        intent.putExtra(EXTRA_INDEX, index);
        intent.putExtra(EXTRA_STARTED_AT, startedAt);
        startActivity(intent);
        finish();
    }

    private static String formatDate(long millis) {
        if (millis <= 0L) return "gần đây";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }

    /**
     * Handle button press action.
     *
     * @param buttonName Display name of the pressed button
     */
    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
