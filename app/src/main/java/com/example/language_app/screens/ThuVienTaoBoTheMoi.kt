package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.example.language_app.DeckStore
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.InputManagerUtil

/**
 * Thư Viện Tạo Bộ Thẻ Mới (Create/Edit Card Set) Activity
 *
 * Shows a "create new deck" popup over the card library, matching the Figma
 * prototype. When launched with [EXTRA_DECK_ID] it edits an existing deck
 * instead of creating a new one; changes are persisted through [DeckStore].
 */
class ThuVienTaoBoTheMoi : BaseActivity() {

    companion object {
        const val EXTRA_DECK_ID = "deck_id"
    }

    private var editTextValue1: String = ""
    private var editTextValue2: String = ""
    private var editingDeckId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_thu_vien_tao_bo_the_moi)
    }

    override fun setupUI() {
        editingDeckId = intent?.getStringExtra(EXTRA_DECK_ID)

        // Setup input fields with TextWatchers
        setupInputFields()

        // Prefill when editing an existing deck.
        prefillForEdit()

        // Setup action buttons
        setupAllButtons()
    }

    /**
     * Setup input field TextWatchers for state tracking.
     */
    private fun setupInputFields() {
        InputManagerUtil.setupTextWatcher(this, R.id.rd7ovbgv499k) { newValue ->
            editTextValue1 = newValue
            logLifecycle("Input 1 changed: $newValue")
        }

        InputManagerUtil.setupTextWatcher(this, R.id.rse0ruylfvxf) { newValue ->
            editTextValue2 = newValue
            logLifecycle("Input 2 changed: $newValue")
        }
    }

    private fun prefillForEdit() {
        val id = editingDeckId ?: return
        val deck = DeckStore.load(this).firstOrNull { it.id == id } ?: return

        editTextValue1 = deck.name
        editTextValue2 = deck.description
        findViewById<EditText>(R.id.rd7ovbgv499k).setText(deck.name)
        findViewById<EditText>(R.id.rse0ruylfvxf).setText(deck.description)
        findViewById<TextView>(R.id.r0c0fepzcj9k8).text = "Sửa bộ thẻ"
        findViewById<TextView>(R.id.r0fj0692zh9n).text = "Lưu"
    }

    /**
     * Setup all action buttons.
     */
    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            R.id.rgoja7wwavk5 to { onButtonPressed() },
            R.id.rjrk83rlv86g to {
                logLifecycle("Deck dialog cancelled")
                finish()
            }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    /**
     * Create a new deck or save the edited deck locally.
     */
    private fun onButtonPressed() {
        val name = editTextValue1.trim()
        val description = editTextValue2.trim()

        if (name.isBlank()) {
            Toast.makeText(this, "Vui lòng nhập tên bộ thẻ", Toast.LENGTH_SHORT).show()
            return
        }
        if (name.length > 60) {
            Toast.makeText(this, "Tên bộ thẻ tối đa 60 ký tự", Toast.LENGTH_SHORT).show()
            return
        }

        val decks = DeckStore.load(this)
        val id = editingDeckId
        val editing = if (id != null) decks.firstOrNull { it.id == id } else null

        if (editing != null) {
            editing.name = name
            editing.description = description
            DeckStore.save(this, decks)
            Toast.makeText(this, "Đã lưu bộ thẻ \"$name\"", Toast.LENGTH_SHORT).show()
        } else {
            val icons = arrayOf("cup", "compass", "idea")
            decks.add(DeckStore.newDeck(name, description, icons[decks.size % icons.size]))
            DeckStore.save(this, decks)
            Toast.makeText(this, "Đã tạo bộ thẻ \"$name\"", Toast.LENGTH_SHORT).show()
        }

        logLifecycle("Saved deck: $name - $description")
        finish()
    }
}
