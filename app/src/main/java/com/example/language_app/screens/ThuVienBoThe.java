package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.AppDialog;
import com.example.language_app.AppNotice;
import com.example.language_app.DeckStore;
import com.example.language_app.HomeActivity;
import com.example.language_app.LoginActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.data.CardRepository;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.data.SavedWords;
import com.example.language_app.data.SyncManager;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.AuthGate;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.InputManagerUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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
    private View searchBox;
    private String searchQuery = "";
    private boolean syncBusy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGate.requireAccount(this)) return;
        setContentView(R.layout.activity_thu_vien_bo_the);
    }

    @Override
    protected void setupUI() {
        deckList = findViewById(R.id.deck_list);
        savedSummary = findViewById(R.id.rgg77p4sp7mf);
        searchBox = findViewById(R.id.deck_search_box);
        InputManagerUtil.setupTextWatcher(this, R.id.deck_search_input, value -> {
            searchQuery = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
            renderDecks();
        });
        reloadDecks();
        setupAllButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload after returning from the create/edit screen.
        if (deckList != null) reloadDecks();
    }

    private void reloadDecks() {
        decks.clear();
        decks.addAll(SavedWords.decksWithCounts(this));
        renderDecks();
        updateSyncBadge();
    }

    private void updateSyncBadge() {
        TextView badge = findViewById(R.id.rv7ifcsige1);
        if (badge == null) return;
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            badge.setText("Chưa đồng bộ");
        } else if (SyncManager.hasPending(this)) {
            badge.setText("Có thay đổi chưa đồng bộ");
        } else {
            badge.setText(SyncManager.hasSynced(this) ? "Đã đồng bộ" : "Chưa đồng bộ");
        }
    }

    private void showSyncOptions() {
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            AppDialog.show(this, "Đăng nhập để đồng bộ",
                    "Đăng nhập để lưu bộ thẻ và từ vào tài khoản.",
                    "Đăng nhập", () -> startActivity(new Intent(this, LoginActivity.class)),
                    "Để sau", false);
            return;
        }
        AppDialog.syncOptions(this, SyncManager.status(this), SyncManager.wifiOnly(this),
                value -> SyncManager.setWifiOnly(this, value), this::confirmAndSync);
    }

    private void confirmAndSync() {
        if (SyncManager.accountMismatch(this)) {
            AppDialog.message(this, "Tài khoản khác", SyncManager.status(this));
            return;
        }
        if (SyncManager.needsBinding(this)) {
            String email = getSharedPreferences("auth", MODE_PRIVATE)
                    .getString("email", "tài khoản này");
            AppDialog.show(this, "Gắn dữ liệu với tài khoản?",
                    "Bộ thẻ và từ trên máy sẽ được đồng bộ với " + email + ".",
                    "Tiếp tục", this::beginSync, "Hủy", false);
        } else beginSync();
    }

    private void beginSync() {
        if (syncBusy) return;
        syncBusy = true;
        SyncManager.sync(this, (success, message) -> {
            syncBusy = false;
            reloadDecks();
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
        LocalCardRepository repo = searchQuery.isEmpty() ? null : new LocalCardRepository(this);
        int shown = 0;
        for (DeckStore.Deck deck : decks) {
            if (!matchesSearch(deck, repo)) continue;
            View item = inflater.inflate(R.layout.item_deck, deckList, false);
            bindDeck(item, deck);
            deckList.addView(item);
            shown++;
        }
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("Không tìm thấy bộ thẻ hoặc từ nào khớp với “" + searchQuery + "”.");
            empty.setTextColor(Color.rgb(117, 128, 120));
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(32), 0, dp(32));
            deckList.addView(empty);
        }
    }

    private boolean matchesSearch(DeckStore.Deck deck, LocalCardRepository repo) {
        if (searchQuery.isEmpty()) return true;
        if (deck.name != null && deck.name.toLowerCase(Locale.ROOT).contains(searchQuery)) {
            return true;
        }
        if (deck.description != null
                && deck.description.toLowerCase(Locale.ROOT).contains(searchQuery)) {
            return true;
        }
        if (repo != null) {
            for (SavedWord card : repo.activeCards(deck.id)) {
                if ((card.word != null && card.word.toLowerCase(Locale.ROOT).contains(searchQuery))
                        || (card.meaningVi != null
                        && card.meaningVi.toLowerCase(Locale.ROOT).contains(searchQuery))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void toggleSearch() {
        if (searchBox == null) return;
        boolean show = searchBox.getVisibility() != View.VISIBLE;
        searchBox.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) {
            searchQuery = "";
            android.widget.EditText input = findViewById(R.id.deck_search_input);
            if (input != null) input.setText("");
            renderDecks();
        } else {
            View input = findViewById(R.id.deck_search_input);
            if (input != null) input.requestFocus();
        }
    }

    private void bindDeck(View item, DeckStore.Deck deck) {
        ((ImageView) item.findViewById(R.id.deck_icon)).setImageResource(iconFor(deck.icon));
        ((TextView) item.findViewById(R.id.deck_name)).setText(deck.name);
        ((TextView) item.findViewById(R.id.deck_subtitle)).setText(
                deck.total + " từ");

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
        reviewLabel.setText("Ôn từ");
        review.setOnClickListener(v -> openReview(deck));

        open.setText(deck.total > 0 ? "Xem " + deck.total + " từ →" : "Mở bộ thẻ →");
        open.setVisibility(View.GONE);
        open.setOnClickListener(v -> openDeck(deck));
        item.setOnClickListener(v -> openDeck(deck));

        item.findViewById(R.id.deck_edit).setOnClickListener(v -> openEditor(deck));
        View delete = item.findViewById(R.id.deck_delete);
        boolean protectedDeck = "seed-everyday".equals(deck.id);
        delete.setVisibility(protectedDeck ? View.GONE : View.VISIBLE);
        if (!protectedDeck) delete.setOnClickListener(v -> confirmDelete(deck));
        item.findViewById(R.id.deck_more).setOnClickListener(
                anchor -> showDeckMenu(anchor, deck));
    }

    private void openReview(DeckStore.Deck deck) {
        if (deck.total == 0) {
            AppNotice.show(this, "Bộ thẻ chưa có từ để ôn");
            return;
        }
        Intent intent = new Intent(this, OnTheMatTu.class);
        intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, deck.id);
        startActivity(intent);
    }

    private void openDeck(DeckStore.Deck deck) {
        Intent intent = new Intent(this, BoTheChiTiet.class);
        intent.putExtra(BoTheChiTiet.EXTRA_DECK_ID, deck.id);
        startActivity(intent);
    }

    private void openEditor(DeckStore.Deck deck) {
        Intent intent = new Intent(this, ThuVienTaoBoTheMoi.class);
        intent.putExtra(ThuVienTaoBoTheMoi.EXTRA_DECK_ID, deck.id);
        startActivity(intent);
    }

    private void confirmDelete(DeckStore.Deck deck) {
        if ("seed-everyday".equals(deck.id)) {
            AppNotice.show(this, "Không thể xóa bộ Everyday English");
            return;
        }
        AppDialog.show(
                this,
                "Xóa bộ thẻ?",
                "Bộ thẻ \"" + deck.name + "\" sẽ bị xóa khỏi thiết bị.",
                "Xóa",
                () -> {
                    new LocalCardRepository(this).markDeckDeleted(deck.id, System.currentTimeMillis());
                    decks.remove(deck);
                    DeckStore.save(this, decks);
                    renderDecks();
                },
                "Hủy",
                true
        );
    }

    /** Xoá mềm toàn bộ thẻ của bộ thẻ sắp bị xoá để chúng không bị mồ côi. */
    private void deleteCardsOf(DeckStore.Deck deck) {
        LocalCardRepository repository = new LocalCardRepository(this);
        for (SavedWord card : repository.activeCards(deck.id)) {
            repository.delete(card.id, new CardRepository.Callback() {
                @Override
                public void onSaved(SavedWord saved) {
                }

                @Override
                public void onError(Exception error) {
                    logLifecycle("Could not delete card " + card.id + ": " + error);
                }
            });
        }
    }

    private void showDeckMenu(View anchor, DeckStore.Deck deck) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Sửa");
        if (!"seed-everyday".equals(deck.id)) menu.getMenu().add("Xóa");
        menu.setOnMenuItemClickListener(item -> {
            if ("Sửa".contentEquals(item.getTitle())) {
                openEditor(deck);
            } else {
                confirmDelete(deck);
            }
            return true;
        });
        menu.show();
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
        buttonConfigs.put(R.id.rbmr7kscszdm, this::toggleSearch);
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
