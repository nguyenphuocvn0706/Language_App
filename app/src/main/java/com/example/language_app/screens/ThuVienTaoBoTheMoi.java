package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.DeckStore;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.InputManagerUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Thư Viện Tạo Bộ Thẻ Mới (Create/Edit Card Set) Activity
 *
 * <p>Shows a "create new deck" popup over the card library, matching the Figma
 * prototype. When launched with {@link #EXTRA_DECK_ID} it edits an existing deck
 * instead of creating a new one; changes are persisted through {@link DeckStore}.
 */
public class ThuVienTaoBoTheMoi extends BaseActivity {

    public static final String EXTRA_DECK_ID = "deck_id";

    private String editTextValue1 = "";
    private String editTextValue2 = "";
    private String editingDeckId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thu_vien_tao_bo_the_moi);
    }

    @Override
    protected void setupUI() {
        editingDeckId = getIntent() == null
                ? null : getIntent().getStringExtra(EXTRA_DECK_ID);

        setupInputFields();
        prefillForEdit();
        setupAllButtons();
    }

    /**
     * Setup input field TextWatchers for state tracking.
     */
    private void setupInputFields() {
        InputManagerUtil.setupTextWatcher(this, R.id.rd7ovbgv499k, newValue -> {
            editTextValue1 = newValue;
            logLifecycle("Input 1 changed: " + newValue);
        });

        InputManagerUtil.setupTextWatcher(this, R.id.rse0ruylfvxf, newValue -> {
            editTextValue2 = newValue;
            logLifecycle("Input 2 changed: " + newValue);
        });
    }

    private void prefillForEdit() {
        String id = editingDeckId;
        if (id == null) return;
        DeckStore.Deck deck = findById(DeckStore.load(this), id);
        if (deck == null) return;

        editTextValue1 = deck.name;
        editTextValue2 = deck.description;
        EditText nameInput = findViewById(R.id.rd7ovbgv499k);
        EditText descriptionInput = findViewById(R.id.rse0ruylfvxf);
        nameInput.setText(deck.name);
        descriptionInput.setText(deck.description);
        TextView title = findViewById(R.id.r0c0fepzcj9k8);
        TextView save = findViewById(R.id.r0fj0692zh9n);
        title.setText("Sửa bộ thẻ");
        save.setText("Lưu");
    }

    /**
     * Setup all action buttons.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rgoja7wwavk5, this::onButtonPressed);
        buttonConfigs.put(R.id.rjrk83rlv86g, () -> {
            logLifecycle("Deck dialog cancelled");
            finish();
        });

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    /**
     * Create a new deck or save the edited deck locally.
     */
    private void onButtonPressed() {
        String name = editTextValue1.trim();
        String description = editTextValue2.trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tên bộ thẻ", Toast.LENGTH_SHORT).show();
            return;
        }
        if (name.length() > 60) {
            Toast.makeText(this, "Tên bộ thẻ tối đa 60 ký tự", Toast.LENGTH_SHORT).show();
            return;
        }

        List<DeckStore.Deck> decks = DeckStore.load(this);
        DeckStore.Deck editing = editingDeckId == null
                ? null : findById(decks, editingDeckId);

        if (editing != null) {
            editing.name = name;
            editing.description = description;
            DeckStore.save(this, decks);
            Toast.makeText(this, "Đã lưu bộ thẻ \"" + name + "\"", Toast.LENGTH_SHORT).show();
        } else {
            String[] icons = {"cup", "compass", "idea"};
            decks.add(DeckStore.newDeck(name, description, icons[decks.size() % icons.length]));
            DeckStore.save(this, decks);
            Toast.makeText(this, "Đã tạo bộ thẻ \"" + name + "\"", Toast.LENGTH_SHORT).show();
        }

        logLifecycle("Saved deck: " + name + " - " + description);
        finish();
    }

    private DeckStore.Deck findById(List<DeckStore.Deck> decks, String id) {
        for (DeckStore.Deck deck : decks) {
            if (id.equals(deck.id)) return deck;
        }
        return null;
    }
}
