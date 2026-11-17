package com.example.language_app.screens;

import android.content.Intent;
import android.os.Bundle;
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
 * Ôn Thể Mát Nghĩa (Meaning Flashcard) Activity
 * Displays the meaning side of a saved word and moves to the next card.
 */
public class OnTheMatNghia extends BaseActivity {

    private final List<SavedWord> cards = new ArrayList<>();
    private DeckStore.Deck deck;
    private String deckId;
    private int index;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_the_mat_nghia);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        if (!loadCards()) return;
        bindCard();
        setupAllButtons();
    }

    private boolean loadCards() {
        Intent intent = getIntent();
        deckId = intent == null ? null : intent.getStringExtra(OnTheMatTu.EXTRA_DECK_ID);
        index = intent == null ? 0 : intent.getIntExtra(OnTheMatTu.EXTRA_INDEX, 0);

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

        ((TextView) findViewById(R.id.rlfymn9u817q)).setText(deck.name);
        ((TextView) findViewById(R.id.rdehnbwbnz1))
                .setText("Phiên ôn tập · " + cards.size() + " từ");
        ((TextView) findViewById(R.id.ryt3jdvwai4))
                .setText("Thẻ " + (index + 1) + " / " + cards.size());
        ((TextView) findViewById(R.id.rhw2qwmwp0gh))
                .setText("Đánh giá để chuyển sang thẻ tiếp theo");

        ((TextView) findViewById(R.id.rmjgzg3xlprt))
                .setText("Đã lưu " + formatDate(card.createdAt));
        ((TextView) findViewById(R.id.rf8dbi8nbxo8)).setText(card.word);

        TextView phonetic = findViewById(R.id.rfzlk1scy8);
        if (card.phonetic == null || card.phonetic.trim().isEmpty()) {
            phonetic.setVisibility(View.GONE);
        } else {
            phonetic.setVisibility(View.VISIBLE);
            phonetic.setText(card.phonetic);
        }

        TextView meaning = findViewById(R.id.riid24lvhxja);
        String meaningText = firstNonEmpty(card.meaningVi, card.definitionEn);
        meaning.setText(meaningText.isEmpty() ? "Chưa có nghĩa" : meaningText);

        TextView definition = findViewById(R.id.r4ur0aa84adf);
        if (card.definitionEn == null || card.definitionEn.trim().isEmpty()) {
            definition.setVisibility(View.GONE);
        } else {
            definition.setVisibility(View.VISIBLE);
            definition.setText(card.definitionEn);
        }

        TextView example = findViewById(R.id.rw7b41g2fw19);
        String exampleText = firstNonEmpty(card.exampleEn, card.sentence);
        View exampleBlock = findViewById(R.id.rzkgyko9ahh);
        if (exampleText.isEmpty()) {
            exampleBlock.setVisibility(View.GONE);
        } else {
            exampleBlock.setVisibility(View.VISIBLE);
            example.setText(exampleText);
        }

        // Chưa có bản dịch câu ví dụ và audio, ẩn các phần tử đó.
        findViewById(R.id.rzbj97s60p4).setVisibility(View.GONE);
        findViewById(R.id.r2ae3n9t8css).setVisibility(View.GONE);
    }

    /**
     * Load all flashcard images.
     */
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

    /**
     * Setup all action buttons.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.r6p8w0xnxz36, this::finish);
        buttonConfigs.put(R.id.rnryavf1owq8, () -> onButtonPressed());
        buttonConfigs.put(R.id.rd87ztt03w3u, this::advance);
        buttonConfigs.put(R.id.rb89yuw0am4n, this::advance);
        buttonConfigs.put(R.id.rafc62n5ga2l, this::advance);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void advance() {
        if (index + 1 < cards.size()) {
            Intent intent = new Intent(this, OnTheMatTu.class);
            intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, deckId);
            intent.putExtra(OnTheMatTu.EXTRA_INDEX, index + 1);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Đã ôn xong " + cards.size() + " từ", Toast.LENGTH_SHORT).show();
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

    /**
     * Handle button press action.
     */
    private void onButtonPressed() {
        logLifecycle("Word category tapped");
    }
}
