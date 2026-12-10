package com.example.language_app.screens;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.AuthApi;
import com.example.language_app.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONArray;
import org.json.JSONObject;

/** Displays the current account's saved words in one deck from Azure. */
public final class SavedWordsActivity extends AppCompatActivity {
    public static final String EXTRA_DECK_ID = "deck_id";
    public static final String EXTRA_DECK_NAME = "deck_name";

    private static final int INK = Color.rgb(32, 62, 47);
    private static final int MUTED = Color.rgb(116, 133, 122);
    private static final int GREEN = Color.rgb(39, 112, 68);

    private LinearLayout list;
    private TextView count;
    private String deckId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_words);
        deckId = getIntent().getStringExtra(EXTRA_DECK_ID);
        if (deckId == null) deckId = "";
        String deckName = getIntent().getStringExtra(EXTRA_DECK_NAME);
        ((TextView) findViewById(R.id.saved_deck_title)).setText(
                deckName == null ? "Bộ thẻ" : deckName);
        list = findViewById(R.id.saved_word_list);
        count = findViewById(R.id.saved_count);
        findViewById(R.id.saved_back).setOnClickListener(v -> finish());
        findViewById(R.id.saved_refresh).setOnClickListener(v -> loadWords());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWords();
    }

    private void loadWords() {
        count.setText("Đang tải từ Azure...");
        list.removeAllViews();
        AuthApi.authenticated(this, "GET", "/api/words", null, (status, body) -> {
            if (isFinishing() || isDestroyed()) return;
            list.removeAllViews();
            if (status != 200) {
                count.setText("Chưa tải được từ");
                showMessage(body.optString("error", "Kiểm tra kết nối rồi nhấn Làm mới."));
                return;
            }
            JSONArray words = body.optJSONArray("words");
            int visible = 0;
            if (words != null) for (int i = 0; i < words.length(); i++) {
                JSONObject word = words.optJSONObject(i);
                if (word != null && deckId.equals(word.optString("deckId"))) {
                    addWord(word);
                    visible++;
                }
            }
            count.setText(visible + " từ đã lưu trong bộ thẻ này");
            if (visible == 0) showMessage("Chưa có từ nào trong bộ thẻ này.\nHãy chọn một từ và nhấn Lưu vào bộ thẻ.");
        });
    }

    private void addWord(JSONObject word) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_saved_word, list, false);
        ((TextView) card.findViewById(R.id.saved_word_title)).setText(word.optString("word"));
        TextView meaning = card.findViewById(R.id.saved_word_meaning);
        String meaningText = word.optString("meaningVi");
        meaning.setText(meaningText.isEmpty() ? word.optString("definitionEn") : meaningText);
        card.setOnClickListener(v -> showDetail(word));
        list.addView(card);
    }

    private void showMessage(String message) {
        TextView empty = new TextView(this);
        empty.setText(message);
        empty.setTextColor(MUTED);
        empty.setTextSize(15);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(20), dp(56), dp(20), dp(56));
        list.addView(empty);
    }

    private void showDetail(JSONObject word) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setBackgroundColor(Color.WHITE);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(28), dp(28), dp(28), dp(40));
        scroll.addView(content);

        TextView eyebrow = label("TỪ VỰNG");
        content.addView(eyebrow);
        TextView title = text(word.optString("word"), 30, INK, true);
        title.setPadding(0, dp(5), 0, dp(4));
        content.addView(title);
        addField(content, null, word.optString("phonetic"), 16, MUTED);
        addField(content, "NGHĨA TIẾNG VIỆT", word.optString("meaningVi"), 20, INK);
        addField(content, "ĐỊNH NGHĨA", word.optString("definitionEn"), 16, INK);
        addField(content, "VÍ DỤ", word.optString("exampleEn"), 16, INK);
        addField(content, "NGỮ CẢNH ĐÃ LƯU", word.optString("sentence"), 16, INK);

        dialog.setContentView(scroll);
        dialog.show();
    }

    private void addField(LinearLayout parent, String heading, String value, int size, int color) {
        if (value == null || value.isEmpty()) return;
        if (heading != null) {
            TextView section = label(heading);
            section.setPadding(0, dp(26), 0, dp(8));
            parent.addView(section);
        }
        parent.addView(text(value, size, color, false));
    }

    private TextView label(String value) {
        TextView view = text(value, 12, GREEN, true);
        view.setLetterSpacing(0.1f);
        return view;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLineSpacing(dp(2), 1f);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
