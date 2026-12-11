package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.language_app.AppDialog;
import com.example.language_app.AppNotice;
import com.example.language_app.DeckStore;
import com.example.language_app.HomeActivity;
import com.example.language_app.LoginActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SyncManager;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Thư Viện Bộ Thẻ (Card Set Library) Activity
 *
 * <p>Reads the deck list from {@link DeckStore} (local JSON/SharedPreferences), renders
 * one card per deck and supports creating, editing and deleting decks. This
 * replaces the old hard-coded deck cards so the library stays in sync with
 * the shared GitHub project.
 */
public class ThuVienBoThe extends BaseActivity {

    private final List<DeckStore.Deck> decks = new ArrayList<>();
    private LinearLayout deckList;
    private TextView savedSummary;
    private boolean syncBusy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thu_vien_bo_the);
    }

    @Override
    protected void setupUI() {
        deckList = findViewById(R.id.deck_list);
        savedSummary = findViewById(R.id.rgg77p4sp7mf);
        reloadDecks();
        setupAllButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload after returning from the create/edit screen.
        if (deckList != null) reloadDecks();
        updateSyncBadge();
    }

    private void reloadDecks() {
        decks.clear();
        decks.addAll(DeckStore.load(this));
        LocalCardRepository cards = new LocalCardRepository(this);
        for (DeckStore.Deck deck : decks) {
            int actualCount = cards.activeCards(deck.id).size();
            // Số lượng trên thư viện luôn dựa vào thẻ thật, không dùng số mẫu.
            deck.total = actualCount;
            deck.due = actualCount;
            deck.learning = actualCount;
            deck.remembered = 0;
            deck.mastered = 0;
        }
        renderDecks();
        updateSyncBadge();
    }

    private void updateSyncBadge() {
        TextView badge = findViewById(R.id.rv7ifcsige1);
        if (badge == null) return;
        boolean signedIn = !getSharedPreferences("auth", MODE_PRIVATE)
                .getString("token", "").isEmpty();
        badge.setText(!signedIn ? "Đã lưu trên máy"
                : SyncManager.accountMismatch(this) ? "Tài khoản khác"
                : !SyncManager.hasSynced(this) ? "Chưa đồng bộ"
                : SyncManager.hasPending(this) ? "Chờ đồng bộ" : "Đã đồng bộ");
    }

    private void showSyncOptions() {
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            AppDialog.show(this, "Đồng bộ cần đăng nhập",
                    "Đăng nhập để lưu bộ thẻ và từ vựng trên tài khoản của bạn.",
                    "Đăng nhập", () -> startActivity(new Intent(this, LoginActivity.class)),
                    "Để sau", false);
            return;
        }
        AppDialog.syncOptions(this, SyncManager.status(this),
                SyncManager.wifiOnly(this), value -> SyncManager.setWifiOnly(this, value),
                () -> {
                    if (SyncManager.needsBinding(this)) {
                        String email = getSharedPreferences("auth", MODE_PRIVATE)
                                .getString("email", "tài khoản này");
                        AppDialog.show(this, "Gắn dữ liệu với tài khoản?",
                                "Bộ thẻ và từ trên máy sẽ được đồng bộ với " + email + ".",
                                "Tiếp tục", this::beginSync, "Hủy", false);
                    } else {
                        beginSync();
                    }
                });
    }

    private void beginSync() {
        if (syncBusy) return;
        syncBusy = true;
        AppNotice.show(this, "Đang đồng bộ...");
        SyncManager.sync(this, (success, message) -> {
            syncBusy = false;
            if (success) reloadDecks();
            updateSyncBadge();
            AppDialog.message(this, success ? "Đồng bộ hoàn tất" : "Chưa đồng bộ được", message);
        });
    }

    private void renderDecks() {
        deckList.removeAllViews();

        int totalWords = 0;
        for (DeckStore.Deck deck : decks) {
            totalWords += deck.total;
        }
        savedSummary.setText(totalWords + " từ đã lưu · " + decks.size() + " bộ thẻ");

        if (decks.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Chưa có bộ thẻ nào.\nNhấn “Tạo bộ thẻ mới” để bắt đầu.");
            empty.setTextColor(Color.rgb(117, 128, 120));
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(32), 0, dp(32));
            deckList.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (DeckStore.Deck deck : decks) {
            View item = inflater.inflate(R.layout.item_deck, deckList, false);
            bindDeck(item, deck);
            deckList.addView(item);
        }
    }

    private void bindDeck(View item, DeckStore.Deck deck) {
        item.setOnClickListener(v -> openDeck(deck));
        ((ImageView) item.findViewById(R.id.deck_icon)).setImageResource(iconFor(deck.icon));
        ((TextView) item.findViewById(R.id.deck_name)).setText(deck.name);
        ((TextView) item.findViewById(R.id.deck_subtitle)).setText(deck.total + " từ");

        ((TextView) item.findViewById(R.id.deck_count_learning))
                .setText(deck.learning + " đang học");
        ((TextView) item.findViewById(R.id.deck_count_remembered))
                .setText(deck.remembered + " đã nhớ");
        ((TextView) item.findViewById(R.id.deck_count_mastered))
                .setText(deck.mastered + " đã vững");

        setBarWeight(item.findViewById(R.id.deck_bar_learning),
                deck.total == 0 ? 1 : deck.learning);
        setBarWeight(item.findViewById(R.id.deck_bar_due), deck.due);
        setBarWeight(item.findViewById(R.id.deck_bar_mastered), deck.mastered);

        View review = item.findViewById(R.id.deck_review);
        TextView reviewLabel = item.findViewById(R.id.deck_review_label);
        TextView open = item.findViewById(R.id.deck_open);

        review.setVisibility(View.VISIBLE);
        open.setVisibility(View.GONE);
        reviewLabel.setText("Ôn từ");
        review.setOnClickListener(v -> {
            if (deck.total == 0) {
                AppNotice.show(this, "Bộ thẻ chưa có từ để ôn");
            } else {
                openReview(deck);
            }
        });

        item.findViewById(R.id.deck_edit).setOnClickListener(v -> openEditor(deck));
        item.findViewById(R.id.deck_delete).setOnClickListener(v -> confirmDelete(deck));
        item.findViewById(R.id.deck_more).setOnClickListener(
                anchor -> showDeckMenu(deck));
        item.findViewById(R.id.deck_name).setOnClickListener(v -> openDeck(deck));
        item.findViewById(R.id.deck_subtitle).setOnClickListener(v -> openDeck(deck));
    }

    private void openDeck(DeckStore.Deck deck) {
        Intent intent = new Intent(this, BoTheChiTiet.class);
        intent.putExtra(BoTheChiTiet.EXTRA_DECK_ID, deck.id);
        startActivity(intent);
    }

    private void openReview(DeckStore.Deck deck) {
        Intent intent = new Intent(this, OnTheMatTu.class);
        intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, deck.id);
        startActivity(intent);
    }

    private void openEditor(DeckStore.Deck deck) {
        Intent intent = new Intent(this, ThuVienTaoBoTheMoi.class);
        intent.putExtra(ThuVienTaoBoTheMoi.EXTRA_DECK_ID, deck.id);
        startActivity(intent);
    }

    private void confirmDelete(DeckStore.Deck deck) {
        AppDialog.show(
                this,
                "Xóa bộ thẻ?",
                "Bộ thẻ \"" + deck.name + "\" sẽ bị xóa khỏi thiết bị.",
                "Xóa",
                () -> {
                    new LocalCardRepository(this).markDeckDeleted(
                            deck.id, System.currentTimeMillis());
                    decks.remove(deck);
                    DeckStore.save(this, decks);
                    renderDecks();
                },
                "Hủy",
                true
        );
    }

    private void showDeckMenu(DeckStore.Deck deck) {
        AppDialog.select(this, deck.name,
                new String[]{"Sửa bộ thẻ", "Xóa bộ thẻ"},
                index -> {
                    if (index == 0) openEditor(deck);
                    else confirmDelete(deck);
                });
    }

    private int iconFor(String icon) {
        if ("compass".equals(icon)) return R.drawable.ic_tv_deck_compass;
        if ("idea".equals(icon)) return R.drawable.ic_tv_deck_idea;
        return R.drawable.ic_tv_deck_cup;
    }

    private void setBarWeight(View view, int weight) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = Math.max(weight, 0);
        view.setLayoutParams(params);
    }

    /**
     * Setup all action buttons.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.r6jjpgfzisfp, this::showSyncOptions);
        buttonConfigs.put(R.id.rh992chu5mal, this::showSyncOptions);
        buttonConfigs.put(R.id.rr10cv1a64b, () -> {
            logLifecycle("Creating a new deck");
            ScreenNavigator.open(this, ThuVienTaoBoTheMoi.class);
        });

        // Bottom navigation (Figma: Home / Library / Scan / History / Profile).
        buttonConfigs.put(R.id.rumwhjag88od,
                () -> ScreenNavigator.switchTab(this, HomeActivity.class));
        buttonConfigs.put(R.id.rgzmswinnemf,
                () -> ScreenNavigator.switchTab(this, NhanDienVanBan.class));
        buttonConfigs.put(R.id.ryiba6ao2vp,
                () -> ScreenNavigator.switchTab(this, LichSuTraCuu.class));
        buttonConfigs.put(R.id.rolntzz3871,
                () -> ScreenNavigator.switchTab(this, ProfileActivity.class));

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
