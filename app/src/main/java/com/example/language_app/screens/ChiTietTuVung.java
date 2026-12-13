package com.example.language_app.screens;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.DeckStore;
import com.example.language_app.R;
import com.example.language_app.data.CardRepository;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.AuthGate;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Chi Tiết Từ Vựng (Vocabulary Details) Activity.
 *
 * <p>Hiển thị đầy đủ nghĩa tiếng Việt, phiên âm IPA, định nghĩa, câu ví dụ trong ngữ cảnh,
 * nghe phát âm ngoại tuyến ({@link TextToSpeech}) và cho phép chọn bộ thẻ để lưu trực tiếp.
 */
public class ChiTietTuVung extends BaseActivity {

    public static final String EXTRA_WORD = "com.example.language_app.extra.WORD";
    public static final String EXTRA_PHONETIC = "com.example.language_app.extra.PHONETIC";
    public static final String EXTRA_MEANING_VI = "com.example.language_app.extra.MEANING_VI";
    public static final String EXTRA_DEFINITION_EN = "com.example.language_app.extra.DEFINITION_EN";
    public static final String EXTRA_EXAMPLE_EN = "com.example.language_app.extra.EXAMPLE_EN";
    public static final String EXTRA_EXAMPLE_VI = "com.example.language_app.extra.EXAMPLE_VI";
    public static final String EXTRA_BADGE = "com.example.language_app.extra.BADGE";
    public static final String EXTRA_SOURCE_LABEL = "com.example.language_app.extra.SOURCE_LABEL";
    public static final String EXTRA_DECK_ID = "com.example.language_app.extra.DECK_ID";

    private String word = "";
    private String phonetic = "";
    private String meaningVi = "";
    private String definitionEn = "";
    private String exampleEn = "";
    private String exampleVi = "";
    private String badge = "Từ vựng";
    private String sourceLabel = "Từ lịch sử tra cứu";

    private DeckStore.Deck selectedDeck;
    private LocalCardRepository cardRepository;
    private TextToSpeech tts;
    private boolean ttsReady;

    public static Intent createIntent(Context context, SavedWord card, String sourceLabel) {
        Intent intent = new Intent(context, ChiTietTuVung.class);
        intent.putExtra(EXTRA_WORD, card.word);
        intent.putExtra(EXTRA_PHONETIC, card.phonetic);
        intent.putExtra(EXTRA_MEANING_VI, card.meaningVi);
        intent.putExtra(EXTRA_DEFINITION_EN, card.definitionEn);
        intent.putExtra(EXTRA_EXAMPLE_EN, firstNonEmpty(card.exampleEn, card.sentence));
        intent.putExtra(EXTRA_EXAMPLE_VI, card.exampleVi);
        intent.putExtra(EXTRA_BADGE, "Đã lưu");
        intent.putExtra(EXTRA_SOURCE_LABEL, sourceLabel);
        intent.putExtra(EXTRA_DECK_ID, card.deckId);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_tu_vung);
    }

    @Override
    protected void setupUI() {
        cardRepository = new LocalCardRepository(this);
        initTts();
        loadAllImages();
        readExtras();
        ensureDeck();
        bindContent();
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

    private void readExtras() {
        Intent intent = getIntent();
        if (intent == null) return;
        word = nonNull(intent.getStringExtra(EXTRA_WORD));
        phonetic = nonNull(intent.getStringExtra(EXTRA_PHONETIC));
        meaningVi = nonNull(intent.getStringExtra(EXTRA_MEANING_VI));
        definitionEn = nonNull(intent.getStringExtra(EXTRA_DEFINITION_EN));
        exampleEn = nonNull(intent.getStringExtra(EXTRA_EXAMPLE_EN));
        exampleVi = nonNull(intent.getStringExtra(EXTRA_EXAMPLE_VI));
        String b = intent.getStringExtra(EXTRA_BADGE);
        if (b != null && !b.trim().isEmpty()) badge = b.trim();
        String s = intent.getStringExtra(EXTRA_SOURCE_LABEL);
        if (s != null && !s.trim().isEmpty()) sourceLabel = s.trim();
    }

    private void ensureDeck() {
        List<DeckStore.Deck> decks = DeckStore.load(this);
        if (decks.isEmpty()) return;
        String wantedId = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_DECK_ID);
        selectedDeck = decks.get(0);
        if (wantedId != null) {
            for (DeckStore.Deck deck : decks) {
                if (wantedId.equals(deck.id)) {
                    selectedDeck = deck;
                    break;
                }
            }
        }
    }

    private void bindContent() {
        ((TextView) findViewById(R.id.rcgulujgtsbu)).setText(badge);
        ((TextView) findViewById(R.id.rfjvpw5b75y)).setText(sourceLabel);
        ((TextView) findViewById(R.id.r5dnovzc9393)).setText(word.isEmpty() ? "—" : word);

        TextView phoneticView = findViewById(R.id.rbln8al5i6dj);
        if (phonetic.isEmpty()) {
            phoneticView.setVisibility(View.GONE);
        } else {
            phoneticView.setVisibility(View.VISIBLE);
            phoneticView.setText(phonetic);
        }

        TextView meaningView = findViewById(R.id.r67fthkrxiyx);
        meaningView.setText(meaningVi.isEmpty() ? "Chưa có nghĩa tiếng Việt" : meaningVi);

        TextView defView = findViewById(R.id.r29gnpyv3nbn);
        if (definitionEn.isEmpty()) {
            defView.setVisibility(View.GONE);
        } else {
            defView.setVisibility(View.VISIBLE);
            defView.setText(definitionEn);
        }

        View contextCard = findViewById(R.id.rvl6ff2esf6);
        TextView exEnView = findViewById(R.id.r8uj9rkynub4);
        TextView exViView = findViewById(R.id.r0xpqdlfva7vp);
        if (exampleEn.isEmpty() && exampleVi.isEmpty()) {
            contextCard.setVisibility(View.GONE);
        } else {
            contextCard.setVisibility(View.VISIBLE);
            exEnView.setText(exampleEn);
            exEnView.setVisibility(exampleEn.isEmpty() ? View.GONE : View.VISIBLE);
            exViView.setText(exampleVi);
            exViView.setVisibility(exampleVi.isEmpty() ? View.GONE : View.VISIBLE);
        }

        updateDeckAndSaveLabel();
    }

    private void updateDeckAndSaveLabel() {
        TextView deckNameView = findViewById(R.id.rchwbvmouzw8);
        TextView saveLabel = findViewById(R.id.rzm4yh15h5v);
        if (selectedDeck != null) {
            deckNameView.setText(selectedDeck.name);
            boolean exists = !word.isEmpty() && cardRepository.contains(selectedDeck.id, word);
            saveLabel.setText(exists ? "Cập nhật trong bộ thẻ" : "Lưu vào bộ thẻ");
        } else {
            deckNameView.setText("Chưa có bộ thẻ");
            saveLabel.setText("Lưu vào bộ thẻ");
        }
    }

    private void showDeckPicker() {
        if (!AuthGate.requireForSave(this)) return;
        List<DeckStore.Deck> decks = DeckStore.load(this);
        if (decks.isEmpty()) return;
        String[] names = new String[decks.size()];
        for (int i = 0; i < decks.size(); i++) {
            names[i] = decks.get(i).name;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Chọn bộ thẻ")
                .setItems(names, (dialog, which) -> {
                    selectedDeck = decks.get(which);
                    updateDeckAndSaveLabel();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveWord() {
        if (!AuthGate.requireForSave(this)) return;
        if (word.isEmpty()) {
            Toast.makeText(this, "Không có từ để lưu", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedDeck == null) {
            Toast.makeText(this, "Chưa có bộ thẻ nào", Toast.LENGTH_SHORT).show();
            return;
        }

        SavedWord card = new SavedWord(word);
        card.deckId = selectedDeck.id;
        card.phonetic = phonetic;
        card.meaningVi = meaningVi;
        card.definitionEn = definitionEn;
        card.exampleEn = exampleEn;
        card.exampleVi = exampleVi;
        card.sentence = exampleEn;

        cardRepository.save(card, new CardRepository.Callback() {
            @Override
            public void onSaved(SavedWord stored) {
                updateDeckAndSaveLabel();
                Intent intent = new Intent(ChiTietTuVung.this, ChiTietTuVungDaLuuThanhCong.class);
                intent.putExtra(ChiTietTuVungDaLuuThanhCong.EXTRA_WORD, stored.word);
                intent.putExtra(ChiTietTuVungDaLuuThanhCong.EXTRA_DECK_NAME, selectedDeck.name);
                startActivity(intent);
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(ChiTietTuVung.this, R.string.save_failed, Toast.LENGTH_SHORT).show();
            }
        });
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

    private void speak(String text) {
        if (text == null || text.trim().isEmpty()) return;
        if (!ttsReady || tts == null) {
            Toast.makeText(this, "Thiết bị chưa sẵn sàng phát âm tiếng Anh",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        tts.speak(text.trim(), TextToSpeech.QUEUE_FLUSH, null,
                "vocab_detail_" + System.currentTimeMillis());
    }

    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.rt2migmiedv,
                R.id.ri5hixk2jl3i,
                R.id.rd4sbei838pk,
                R.id.r1v4xw62nlfx,
                R.id.r9eh44y396su,
                R.id.rbnp6yj9stae,
                R.id.rrqffe5fcz6o,
                R.id.rsavx945y5y
        };
        int[] drawables = {
                R.drawable.figma_kntgd6zh,
                R.drawable.figma_fplwfsal,
                R.drawable.figma_78gkwtqp,
                R.drawable.figma_jzgmkzef,
                R.drawable.figma_dyvmpism,
                R.drawable.figma_l1l5qfxo,
                R.drawable.figma_uhnr73df,
                R.drawable.figma_3trvy6rx
        };

        for (int i = 0; i < imageViewIds.length; i++) {
            ImageView imageView = findViewById(imageViewIds[i]);
            ImageLoaderUtil.loadImage(this, drawables[i], imageView);
        }
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.ri5hixk2jl3i, this::finish);
        buttonConfigs.put(R.id.rl3yc6ysrfa, () -> speak(word));
        buttonConfigs.put(R.id.r9eh44y396su, () -> speak(exampleEn));
        buttonConfigs.put(R.id.r7kwsfs3hbbt, this::showDeckPicker);
        buttonConfigs.put(R.id.rlo4dj5ke9b, this::saveWord);
        buttonConfigs.put(R.id.rd4sbei838pk, () -> {
            if (!word.isEmpty()) {
                WordSheetFragment sheet = WordSheetFragment.newInstance(
                        word, exampleEn.isEmpty() ? word : exampleEn, 0,
                        word.contains(" ") ? word : "");
                sheet.show(getSupportFragmentManager(), "detail_word_sheet");
            }
        });

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private static String nonNull(String value) {
        return value == null ? "" : value.trim();
    }

    private static String firstNonEmpty(String first, String second) {
        if (first != null && !first.trim().isEmpty()) return first.trim();
        return second == null ? "" : second.trim();
    }
}
