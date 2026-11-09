package com.example.language_app.screens

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import com.example.language_app.AppDialog
import com.example.language_app.DeckStore
import com.example.language_app.HomeActivity
import com.example.language_app.ProfileActivity
import com.example.language_app.R
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Thư Viện Bộ Thẻ (Card Set Library) Activity
 *
 * Reads the deck list from [DeckStore] (local JSON/SharedPreferences), renders
 * one card per deck and supports creating, editing and deleting decks. This
 * replaces the old hard-coded deck cards so the library stays in sync with
 * the shared GitHub project.
 */
class ThuVienBoThe : BaseActivity() {

    private val decks = mutableListOf<DeckStore.Deck>()
    private lateinit var deckList: LinearLayout
    private lateinit var savedSummary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_thu_vien_bo_the)
    }

    override fun setupUI() {
        deckList = findViewById(R.id.deck_list)
        savedSummary = findViewById(R.id.rgg77p4sp7mf)
        reloadDecks()
        setupAllButtons()
    }

    override fun onResume() {
        super.onResume()
        // Reload after returning from the create/edit screen.
        if (::deckList.isInitialized) reloadDecks()
    }

    private fun reloadDecks() {
        decks.clear()
        decks.addAll(DeckStore.load(this))
        renderDecks()
    }

    private fun renderDecks() {
        deckList.removeAllViews()

        val totalWords = decks.sumOf { it.total }
        savedSummary.text = "$totalWords từ đã lưu · ${decks.size} bộ thẻ"

        if (decks.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Chưa có bộ thẻ nào.\nNhấn “Tạo bộ thẻ mới” để bắt đầu."
                setTextColor(Color.rgb(117, 128, 120))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, dp(32), 0, dp(32))
            }
            deckList.addView(empty)
            return
        }

        val inflater = LayoutInflater.from(this)
        for (deck in decks) {
            val item = inflater.inflate(R.layout.item_deck, deckList, false)
            bindDeck(item, deck)
            deckList.addView(item)
        }
    }

    private fun bindDeck(item: View, deck: DeckStore.Deck) {
        item.findViewById<ImageView>(R.id.deck_icon).setImageResource(iconFor(deck.icon))
        item.findViewById<TextView>(R.id.deck_name).text = deck.name
        item.findViewById<TextView>(R.id.deck_subtitle).text =
            "${deck.total} từ · ${deck.due} từ đến hạn ôn"

        item.findViewById<TextView>(R.id.deck_count_learning).text = "${deck.learning} đang học"
        item.findViewById<TextView>(R.id.deck_count_remembered).text = "${deck.remembered} đã nhớ"
        item.findViewById<TextView>(R.id.deck_count_mastered).text = "${deck.mastered} đã vững"

        setBarWeight(item.findViewById(R.id.deck_bar_learning),
            if (deck.total == 0) 1 else deck.learning)
        setBarWeight(item.findViewById(R.id.deck_bar_due), deck.due)
        setBarWeight(item.findViewById(R.id.deck_bar_mastered), deck.mastered)

        val review = item.findViewById<View>(R.id.deck_review)
        val reviewLabel = item.findViewById<TextView>(R.id.deck_review_label)
        val open = item.findViewById<TextView>(R.id.deck_open)

        if (deck.due > 0) {
            review.visibility = View.VISIBLE
            open.visibility = View.GONE
            reviewLabel.text = "Ôn ${deck.due} từ"
            review.setOnClickListener { openReview() }
        } else {
            review.visibility = View.GONE
            open.visibility = View.VISIBLE
            open.setOnClickListener { openReview() }
        }

        item.findViewById<View>(R.id.deck_edit).setOnClickListener { openEditor(deck) }
        item.findViewById<View>(R.id.deck_delete).setOnClickListener { confirmDelete(deck) }
        item.findViewById<View>(R.id.deck_more).setOnClickListener { anchor ->
            showDeckMenu(anchor, deck)
        }
    }

    private fun openReview() {
        ScreenNavigator.open(this, OnTheMatTu::class.java)
    }

    private fun openEditor(deck: DeckStore.Deck) {
        startActivity(
            Intent(this, ThuVienTaoBoTheMoi::class.java)
                .putExtra(ThuVienTaoBoTheMoi.EXTRA_DECK_ID, deck.id)
        )
    }

    private fun confirmDelete(deck: DeckStore.Deck) {
        AppDialog.show(
            this,
            "Xóa bộ thẻ?",
            "Bộ thẻ \"${deck.name}\" sẽ bị xóa khỏi thiết bị.",
            "Xóa",
            {
                decks.remove(deck)
                DeckStore.save(this, decks)
                renderDecks()
            },
            "Hủy",
            true
        )
    }

    private fun showDeckMenu(anchor: View, deck: DeckStore.Deck) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Sửa")
        menu.menu.add("Xóa")
        menu.setOnMenuItemClickListener { item ->
            if (item.title.toString() == "Sửa") openEditor(deck) else confirmDelete(deck)
            true
        }
        menu.show()
    }

    private fun iconFor(icon: String): Int = when (icon) {
        "compass" -> R.drawable.ic_tv_deck_compass
        "idea" -> R.drawable.ic_tv_deck_idea
        else -> R.drawable.ic_tv_deck_cup
    }

    private fun setBarWeight(view: View, weight: Int) {
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = weight.coerceAtLeast(0).toFloat()
        view.layoutParams = params
    }

    /**
     * Setup all action buttons.
     */
    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            R.id.r6jjpgfzisfp to { onButtonPressed("On-device filter") },
            R.id.rr10cv1a64b to {
                logLifecycle("Creating a new deck")
                ScreenNavigator.open(this, ThuVienTaoBoTheMoi::class.java)
            },

            // Bottom navigation (Figma: Home / Library / Scan / History / Profile).
            R.id.rumwhjag88od to { ScreenNavigator.switchTab(this, HomeActivity::class.java) },
            R.id.rgzmswinnemf to { ScreenNavigator.switchTab(this, NhanDienVanBan::class.java) },
            R.id.ryiba6ao2vp to { ScreenNavigator.switchTab(this, LichSuTraCuu::class.java) },
            R.id.rolntzz3871 to { ScreenNavigator.switchTab(this, ProfileActivity::class.java) }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    private fun onButtonPressed(buttonName: String) {
        logLifecycle("$buttonName pressed")
    }

    private fun dp(value: Int): Int =
        Math.round(value * resources.displayMetrics.density)
}
