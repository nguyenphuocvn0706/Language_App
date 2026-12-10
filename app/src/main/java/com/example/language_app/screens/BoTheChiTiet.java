package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.language_app.DeckStore;
import com.example.language_app.R;
import com.example.language_app.data.CardRepository;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.utils.BaseActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Chi tiết một bộ thẻ: liệt kê các từ đã lưu, xem nhanh nghĩa và xoá từ.
 *
 * <p>Dữ liệu lấy trực tiếp từ {@link LocalCardRepository}; màn này không giữ bản
 * sao riêng nên luôn khớp với những từ vừa lưu ở màn đọc.
 */
public class BoTheChiTiet extends BaseActivity {

    public static final String EXTRA_DECK_ID = "com.example.language_app.extra.DECK_ID";

    private String deckId;
    private DeckStore.Deck deck;
    private final List<SavedWord> cards = new ArrayList<>();

    private LinearLayout wordList;
    private TextView titleView;
    private TextView subtitleView;
    private TextView descriptionView;
    private TextView summaryView;
    private View reviewButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bo_the_chi_tiet);
    }

    @Override
    protected void setupUI() {
        deckId = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_DECK_ID);
        deck = findDeck(deckId);
        if (deck == null) {
            Toast.makeText(this, "Không tìm thấy bộ thẻ", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        wordList = findViewById(R.id.saved_word_list);
        titleView = findViewById(R.id.deck_title);
        subtitleView = findViewById(R.id.deck_subtitle);
        descriptionView = findViewById(R.id.deck_description);
        summaryView = findViewById(R.id.deck_summary);
        reviewButton = findViewById(R.id.deck_review);

        titleView.setText(deck.name);
        descriptionView.setText(deck.description == null ? "" : deck.description);
        descriptionView.setVisibility(
                deck.description == null || deck.description.trim().isEmpty()
                        ? View.GONE : View.VISIBLE);

        findViewById(R.id.deck_back).setOnClickListener(v -> finish());
        reviewButton.setOnClickListener(v -> openReview());

        loadCards();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wordList != null) loadCards();
    }

    private DeckStore.Deck findDeck(String id) {
        if (id == null) return null;
        for (DeckStore.Deck candidate : DeckStore.load(this)) {
            if (id.equals(candidate.id)) return candidate;
        }
        return null;
    }

    private void loadCards() {
        cards.clear();
        cards.addAll(new LocalCardRepository(this).activeCards(deckId));

        summaryView.setText(cards.size() + " từ đã lưu trên thiết bị");
        reviewButton.setVisibility(cards.isEmpty() ? View.GONE : View.VISIBLE);
        subtitleView.setText(cards.size() + " từ");

        renderCards();
    }

    private void renderCards() {
        wordList.removeAllViews();

        if (cards.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Bộ thẻ này chưa có từ nào.\nQuét văn bản, chạm một từ rồi lưu vào bộ thẻ.");
            empty.setTextColor(Color.rgb(117, 128, 120));
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(40), 0, dp(40));
            wordList.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (SavedWord card : cards) {
            View row = inflater.inflate(R.layout.item_saved_word, wordList, false);
            bindCard(row, card);
            wordList.addView(row);
        }
    }

    private void bindCard(View row, SavedWord card) {
        ((TextView) row.findViewById(R.id.saved_word_word)).setText(card.word);

        TextView phonetic = row.findViewById(R.id.saved_word_phonetic);
        if (card.phonetic == null || card.phonetic.trim().isEmpty()) {
            phonetic.setVisibility(View.GONE);
        } else {
            phonetic.setVisibility(View.VISIBLE);
            phonetic.setText(card.phonetic);
        }

        TextView meaning = row.findViewById(R.id.saved_word_meaning);
        String meaningText = firstNonEmpty(card.meaningVi, card.definitionEn);
        meaning.setText(meaningText.isEmpty() ? "Chưa có nghĩa" : meaningText);

        TextView meta = row.findViewById(R.id.saved_word_meta);
        meta.setText("Đã lưu " + formatDate(card.createdAt));

        row.findViewById(R.id.saved_word_row).setOnClickListener(v -> showCardDetails(card));
        row.findViewById(R.id.saved_word_delete).setOnClickListener(v -> confirmDelete(card));
    }

    private void showCardDetails(SavedWord card) {
        StringBuilder message = new StringBuilder();
        appendLine(message, card.meaningVi);
        appendLine(message, card.definitionEn);
        if (card.exampleEn != null && !card.exampleEn.trim().isEmpty()) {
            appendLine(message, "Ví dụ: " + card.exampleEn);
        }
        if (card.sentence != null && !card.sentence.trim().isEmpty()) {
            appendLine(message, "Trong đoạn văn: " + card.sentence);
        }
        if (message.length() == 0) {
            message.append("Chưa có thông tin nghĩa cho từ này.");
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(card.word + (card.phonetic == null ? "" : "  " + card.phonetic))
                .setMessage(message.toString().trim())
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Xoá", (d, which) -> confirmDelete(card))
                .create();
        dialog.show();
    }

    private void confirmDelete(SavedWord card) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xoá từ?")
                .setMessage("Xoá \"" + card.word + "\" khỏi bộ thẻ?")
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xoá", (dialog, which) -> deleteCard(card))
                .show();
    }

    private void deleteCard(SavedWord card) {
        new LocalCardRepository(this).delete(card.id, new CardRepository.Callback() {
            @Override
            public void onSaved(SavedWord saved) {
                Toast.makeText(BoTheChiTiet.this,
                        "Đã xoá \"" + card.word + "\" khỏi bộ thẻ", Toast.LENGTH_SHORT).show();
                loadCards();
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(BoTheChiTiet.this,
                        "Không xoá được từ này", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openReview() {
        if (cards.isEmpty()) {
            Toast.makeText(this, "Bộ thẻ chưa có từ để ôn", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, OnTheMatTu.class);
        intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, deckId);
        startActivity(intent);
    }

    private static String firstNonEmpty(String first, String second) {
        if (first != null && !first.trim().isEmpty()) return first.trim();
        return second == null ? "" : second.trim();
    }

    private static void appendLine(StringBuilder builder, String value) {
        if (value == null || value.trim().isEmpty()) return;
        if (builder.length() > 0) builder.append("\n\n");
        builder.append(value.trim());
    }

    private static String formatDate(long millis) {
        if (millis <= 0L) return "không rõ";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
