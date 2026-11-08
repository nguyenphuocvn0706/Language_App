package com.example.language_app;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class ThuVienBoThe extends AppCompatActivity {

    private static final String[] DECK_ICONS = {"cup", "compass", "idea"};

    private final List<DeckStore.Deck> decks = new ArrayList<>();

    private LinearLayout deckList;
    private TextView savedSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thu_vien_bo_the);

        deckList = findViewById(R.id.deck_list);
        savedSummary = findViewById(R.id.rmlt1o2zaj6);

        decks.clear();
        decks.addAll(DeckStore.load(this));

        findViewById(R.id.rn2i41jefjv).setOnClickListener(v -> showDeckDialog(null));

        findViewById(R.id.rjrra92w3cjj).setOnClickListener(v -> openHome());
        findViewById(R.id.rt585stvgec).setOnClickListener(v ->
                showComingSoon("Quét ảnh", "Tính năng Quét ảnh đang được hoàn thiện."));
        findViewById(R.id.recwu6dhemii).setOnClickListener(v ->
                showComingSoon("Lịch sử", "Tính năng Lịch sử đang được hoàn thiện."));
        findViewById(R.id.rxuil1b4j7nn).setOnClickListener(v -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                AppDialog.show(this, "Cần đăng nhập",
                        "Hãy đăng nhập để sử dụng trang cá nhân và lưu thông tin của bạn.",
                        "Đăng nhập", () -> startActivity(new Intent(this, LoginActivity.class)),
                        "Để sau", false);
            } else {
                startActivity(new Intent(this, ProfileActivity.class));
            }
        });

        renderDecks();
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
            empty.setTextSize(14);
            empty.setGravity(android.view.Gravity.CENTER);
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
        ImageView icon = item.findViewById(R.id.deck_icon);
        icon.setImageResource(iconFor(deck.icon));

        TextView name = item.findViewById(R.id.deck_name);
        name.setText(deck.name);

        TextView subtitle = item.findViewById(R.id.deck_subtitle);
        subtitle.setText(deck.total + " từ · " + deck.due + " từ đến hạn ôn");

        TextView learning = item.findViewById(R.id.deck_count_learning);
        learning.setText(deck.learning + " đang học");

        TextView remembered = item.findViewById(R.id.deck_count_remembered);
        remembered.setText(deck.remembered + " đã nhớ");

        TextView mastered = item.findViewById(R.id.deck_count_mastered);
        mastered.setText(deck.mastered + " đã vững");

        setBarWeight(item.findViewById(R.id.deck_bar_learning),
                deck.total == 0 ? 1 : deck.learning);
        setBarWeight(item.findViewById(R.id.deck_bar_due), deck.due);
        setBarWeight(item.findViewById(R.id.deck_bar_mastered), deck.mastered);

        View review = item.findViewById(R.id.deck_review);
        TextView reviewLabel = item.findViewById(R.id.deck_review_label);
        TextView open = item.findViewById(R.id.deck_open);

        if (deck.due > 0) {
            review.setVisibility(View.VISIBLE);
            open.setVisibility(View.GONE);
            reviewLabel.setText("Ôn " + deck.due + " từ");
            review.setOnClickListener(v ->
                    showComingSoon("Sắp ra mắt", "Chế độ ôn tập đang được hoàn thiện."));
        } else {
            review.setVisibility(View.GONE);
            open.setVisibility(View.VISIBLE);
            open.setOnClickListener(v ->
                    showComingSoon("Sắp ra mắt", "Chi tiết bộ thẻ đang được hoàn thiện."));
        }

        item.findViewById(R.id.deck_edit).setOnClickListener(v -> showDeckDialog(deck));
        item.findViewById(R.id.deck_delete).setOnClickListener(v -> confirmDelete(deck));
        item.findViewById(R.id.deck_more).setOnClickListener(v -> showDeckMenu(v, deck));
    }

    private void showDeckMenu(View anchor, DeckStore.Deck deck) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Sửa");
        menu.getMenu().add("Xóa");
        menu.setOnMenuItemClickListener(item -> {
            if ("Sửa".contentEquals(item.getTitle())) {
                showDeckDialog(deck);
            } else {
                confirmDelete(deck);
            }
            return true;
        });
        menu.show();
    }

    private void showDeckDialog(DeckStore.Deck existing) {
        Dialog dialog = new Dialog(this, R.style.Theme_Language_App_Dialog);
        dialog.setContentView(R.layout.dialog_create_deck);

        Window window = dialog.getWindow();
        int width = Math.min(
                getResources().getDisplayMetrics().widthPixels - dp(32),
                dp(420));
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = width;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            params.dimAmount = 0.45f;
            window.setAttributes(params);
        }

        TextView title = dialog.findViewById(R.id.create_deck_title);
        EditText nameInput = dialog.findViewById(R.id.create_deck_name);
        EditText descriptionInput = dialog.findViewById(R.id.create_deck_description);
        TextView submitLabel = dialog.findViewById(R.id.create_deck_submit_label);

        if (existing == null) {
            title.setText("Tạo bộ thẻ mới");
            submitLabel.setText("Tạo bộ thẻ");
        } else {
            title.setText("Sửa bộ thẻ");
            submitLabel.setText("Lưu");
            nameInput.setText(existing.name);
            nameInput.setSelection(nameInput.length());
            descriptionInput.setText(existing.description == null ? "" : existing.description);
        }

        dialog.findViewById(R.id.create_deck_cancel)
                .setOnClickListener(v -> dialog.dismiss());

        dialog.findViewById(R.id.create_deck_submit).setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            String description = descriptionInput.getText().toString().trim();

            if (name.isEmpty()) {
                nameInput.setError("Vui lòng nhập tên bộ thẻ");
                return;
            }
            if (name.length() > 60) {
                nameInput.setError("Tên bộ thẻ tối đa 60 ký tự");
                return;
            }

            if (existing == null) {
                String icon = DECK_ICONS[decks.size() % DECK_ICONS.length];
                decks.add(DeckStore.newDeck(name, description, icon));
            } else {
                existing.name = name;
                existing.description = description;
            }

            DeckStore.save(this, decks);
            dialog.dismiss();
            renderDecks();
        });

        dialog.show();
        if (window != null) {
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void confirmDelete(DeckStore.Deck deck) {
        AppDialog.show(this, "Xóa bộ thẻ?",
                "Bộ thẻ \"" + deck.name + "\" sẽ bị xóa khỏi thiết bị.",
                "Xóa", () -> {
                    decks.remove(deck);
                    DeckStore.save(this, decks);
                    renderDecks();
                }, "Hủy", true);
    }

    private int iconFor(String icon) {
        if ("compass".equals(icon)) {
            return R.drawable.ic_tv_deck_compass;
        }
        if ("idea".equals(icon)) {
            return R.drawable.ic_tv_deck_idea;
        }
        return R.drawable.ic_tv_deck_cup;
    }

    private void setBarWeight(View view, int weight) {
        LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = weight;
        view.setLayoutParams(params);
    }

    private void showComingSoon(String title, String message) {
        AppDialog.message(this, title, message);
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
