package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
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
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Chi tiết một bộ thẻ: liệt kê các từ đã lưu, nghe phát âm ngoại tuyến, thêm/sửa/xoá từ
 * và mở màn hình chi tiết hoặc bắt đầu ôn tập SRS.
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

    private TextToSpeech tts;
    private boolean ttsReady;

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
        findViewById(R.id.deck_add_word).setOnClickListener(v -> showCardEditor(null));

        initTts();
        loadCards();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wordList != null) loadCards();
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
            empty.setText("Bộ thẻ này chưa có từ nào.\nNhấn “+ Thêm từ” hoặc quét văn bản/đồ vật để lưu từ.");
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
        meta.setText(stateLabel(card) + " · Đã lưu " + formatDate(card.createdAt));

        row.findViewById(R.id.saved_word_row).setOnClickListener(v ->
                startActivity(ChiTietTuVung.createIntent(this, card, "Từ bộ thẻ " + deck.name)));
        row.findViewById(R.id.saved_word_speak).setOnClickListener(v -> speakWord(card.word));
        row.findViewById(R.id.saved_word_edit).setOnClickListener(v -> showCardEditor(card));
        row.findViewById(R.id.saved_word_delete).setOnClickListener(v -> confirmDelete(card));
    }

    private void showCardEditor(SavedWord editing) {
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_card, null);
        TextInputEditText wordInput = view.findViewById(R.id.edit_card_word);
        TextInputEditText meaningInput = view.findViewById(R.id.edit_card_meaning);
        TextInputEditText phoneticInput = view.findViewById(R.id.edit_card_phonetic);
        TextInputEditText exampleInput = view.findViewById(R.id.edit_card_example);

        if (editing != null) {
            wordInput.setText(editing.word);
            meaningInput.setText(editing.meaningVi);
            phoneticInput.setText(editing.phonetic);
            exampleInput.setText(firstNonEmpty(editing.exampleEn, editing.sentence));
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(editing == null ? "Thêm từ mới" : "Sửa thẻ từ")
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton("Lưu", null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String word = textOf(wordInput);
                    if (word.isEmpty()) {
                        wordInput.setError("Vui lòng nhập từ tiếng Anh");
                        wordInput.requestFocus();
                        return;
                    }
                    SavedWord card = editing != null ? editing : new SavedWord();
                    card.deckId = deckId;
                    card.word = word;
                    card.meaningVi = textOf(meaningInput);
                    card.phonetic = textOf(phoneticInput);
                    card.exampleEn = textOf(exampleInput);
                    card.sentence = card.exampleEn;

                    new LocalCardRepository(this).save(card, new CardRepository.Callback() {
                        @Override
                        public void onSaved(SavedWord stored) {
                            dialog.dismiss();
                            loadCards();
                            Toast.makeText(BoTheChiTiet.this,
                                    editing == null ? "Đã thêm từ mới" : "Đã cập nhật thẻ từ",
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(Exception error) {
                            Toast.makeText(BoTheChiTiet.this, R.string.save_failed,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }));
        dialog.show();
    }

    private void confirmDelete(SavedWord card) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa từ “" + card.word + "”?")
                .setMessage("Từ này sẽ bị xóa khỏi bộ thẻ " + deck.name + ".")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton("Xóa", (dialog, which) ->
                        new LocalCardRepository(this).delete(card.id, new CardRepository.Callback() {
                            @Override
                            public void onSaved(SavedWord deleted) {
                                loadCards();
                            }

                            @Override
                            public void onError(Exception error) {
                                Toast.makeText(BoTheChiTiet.this, "Không xóa được từ này",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }))
                .show();
    }

    private void openReview() {
        Intent intent = new Intent(this, OnTheMatTu.class);
        intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, deckId);
        startActivity(intent);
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

    private void speakWord(String word) {
        if (word == null || word.trim().isEmpty()) return;
        if (!ttsReady || tts == null) {
            Toast.makeText(this, "Thiết bị chưa sẵn sàng phát âm tiếng Anh",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        tts.speak(word.trim(), TextToSpeech.QUEUE_FLUSH, null,
                "deck_word_" + System.currentTimeMillis());
    }

    private static String stateLabel(SavedWord card) {
        if (card.srsState == SavedWord.STATE_MASTERED) return "Đã vững";
        if (card.srsState == SavedWord.STATE_REMEMBERED) return "Đã nhớ";
        return "Đang học";
    }

    private static String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private static String firstNonEmpty(String first, String second) {
        if (first != null && !first.trim().isEmpty()) return first.trim();
        return second == null ? "" : second.trim();
    }

    private static String formatDate(long millis) {
        if (millis <= 0L) return "gần đây";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
