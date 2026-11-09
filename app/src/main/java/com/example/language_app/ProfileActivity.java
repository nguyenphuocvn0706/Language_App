package com.example.language_app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class ProfileActivity extends AppCompatActivity {

    private static final String PREFS = "profile_settings";
    private static final String KEY_GUEST_NAME = "guest_display_name";
    private static final String DEFAULT_GUEST_NAME = "Thiết bị này";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_profile);

        findViewById(R.id.profile_settings).setOnClickListener(v -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                promptLogin("Cài đặt & đồng bộ",
                        "Hãy đăng nhập để đổi ngôn ngữ đồng bộ và quản lý tài khoản.");
                return;
            }
            startActivity(new Intent(this, SettingsActivity.class));
        });
        findViewById(R.id.profile_edit_name).setOnClickListener(v -> changeDisplayName());
        findViewById(R.id.profile_avatar).setOnClickListener(v ->
                startActivity(new Intent(this, AvatarActivity.class)));
        findViewById(R.id.profile_sync).setOnClickListener(v -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                startActivity(new Intent(this, LoginActivity.class));
            }
        });
        findViewById(R.id.profile_home).setOnClickListener(v -> openHome());
        findViewById(R.id.profile_cards).setOnClickListener(v ->
                startActivity(new Intent(this, ThuVienBoThe.class)));
        findViewById(R.id.profile_scan).setOnClickListener(v ->
                AppDialog.message(this, "Sắp ra mắt",
                        "Tính năng Quét ảnh đang được hoàn thiện."));
        findViewById(R.id.profile_history).setOnClickListener(v ->
                AppDialog.message(this, "Sắp ra mắt",
                        "Tính năng Lịch sử đang được hoàn thiện."));
        findViewById(R.id.profile_logout).setOnClickListener(v -> onAccountRow());
        LinearLayout myLayout = findViewById(R.id.languageandsync_clickable);
        myLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create an intent to navigate to the target activity
                Intent intent = new Intent(ProfileActivity.this, LanguageAndSyncActivity.class);
                startActivity(intent);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfile();
        AvatarStore.load(this, findViewById(R.id.profile_avatar));
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            user.reload().addOnSuccessListener(ignored -> refreshProfile());
        }
    }

    private void refreshProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        TextView name = findViewById(R.id.profile_name);
        TextView subtitle = findViewById(R.id.profile_subtitle);
        TextView sync = findViewById(R.id.profile_sync);
        TextView accountLabel = findViewById(R.id.profile_logout_label);
        ImageView accountIcon = findViewById(R.id.profile_logout_icon);

        if (user == null) {
            name.setText(guestName());
            subtitle.setText("Dữ liệu được lưu trên thiết bị");
            sync.setText("Đăng nhập để đồng bộ →");
            sync.setTextColor(Color.rgb(52, 116, 84));
            accountLabel.setText("Đăng nhập");
            accountIcon.setImageResource(R.drawable.ic_user_round);
            return;
        }

        String displayName = user.getDisplayName();
        name.setText(displayName == null || displayName.trim().isEmpty()
                ? "Người học" : displayName);
        subtitle.setText(user.getEmail() == null ? "Tài khoản đã đăng nhập" : user.getEmail());
        sync.setText("Tài khoản của bạn");
        sync.setTextColor(Color.rgb(117, 128, 120));
        accountLabel.setText("Đăng xuất");
        accountIcon.setImageResource(R.drawable.ic_logout);
    }

    private void changeDisplayName() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            AppDialog.text(this, "Đổi tên hiển thị",
                    "Tên này chỉ lưu trên thiết bị của bạn.", guestName(),
                    (newName, prompt) -> {
                        if (!validName(newName, prompt)) return;
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putString(KEY_GUEST_NAME, newName)
                                .apply();
                        prompt.dismiss();
                        refreshProfile();
                    });
            return;
        }

        String initial = ((TextView) findViewById(R.id.profile_name)).getText().toString();
        AppDialog.text(this, "Đổi tên hiển thị", "Tên này sẽ hiển thị trên trang cá nhân.",
                initial, (newName, prompt) -> {
                    if (!validName(newName, prompt)) return;
                    prompt.setBusy(true);
                    UserProfileChangeRequest update = new UserProfileChangeRequest.Builder()
                            .setDisplayName(newName).build();
                    user.updateProfile(update).addOnCompleteListener(this, task -> {
                        prompt.setBusy(false);
                        if (task.isSuccessful()) {
                            refreshProfile();
                            prompt.dismiss();
                            AppDialog.message(this, "Đã đổi tên hiển thị",
                                    "Tên mới đã được lưu vào tài khoản của bạn.");
                        } else {
                            prompt.showError("Không đổi được tên. Hãy thử lại.");
                        }
                    });
                });
    }

    private boolean validName(String name, AppDialog.PasswordPrompt prompt) {
        if (name.isEmpty()) {
            prompt.showError("Vui lòng nhập tên.");
            return false;
        }
        if (name.length() > 40) {
            prompt.showError("Tên chỉ được tối đa 40 ký tự.");
            return false;
        }
        return true;
    }

    private void onAccountRow() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        AppDialog.show(this, "Đăng xuất?",
                "Bạn sẽ cần đăng nhập lại để đồng bộ dữ liệu trên trang cá nhân.",
                "Đăng xuất", () -> {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                }, "Hủy", false);
    }

    private void promptLogin(String title, String message) {
        AppDialog.show(this, title, message,
                "Đăng nhập", () -> startActivity(new Intent(this, LoginActivity.class)),
                "Để sau", false);
    }

    private String guestName() {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(KEY_GUEST_NAME, null);
        return saved == null || saved.trim().isEmpty() ? DEFAULT_GUEST_NAME : saved;
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }
}
