package com.example.language_app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NgonNguVaDongBo;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;
import org.json.JSONObject;

/**
 * Trang cá nhân.
 *
 * <p>Người dùng không cần tài khoản vẫn xem được hồ sơ, đổi tên hiển thị (lưu trên máy),
 * đổi ảnh đại diện và chuyển giữa các tab. Các mục cần tài khoản (cài đặt, đổi mật khẩu /
 * email, đăng xuất, đồng bộ) sẽ nhắc đăng nhập.
 *
 * <p>Khi đã đăng nhập, hồ sơ được tải từ backend qua {@link AuthApi}.
 */
public class ProfileActivity extends AppCompatActivity {

    private static final String PREFS = "profile_settings";
    private static final String KEY_GUEST_NAME = "guest_display_name";
    private static final String DEFAULT_GUEST_NAME = "Thiết bị này";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_profile);

        findViewById(R.id.profile_settings).setOnClickListener(v -> {
            if (!isSignedIn()) {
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
            if (!isSignedIn()) {
                startActivity(new Intent(this, LoginActivity.class));
            } else {
                AppDialog.message(this, "Đồng bộ đang được hoàn thiện",
                        "Bạn đã đăng nhập. Đồng bộ bộ thẻ giữa các thiết bị sẽ sớm được bật.");
            }
        });
        findViewById(R.id.profile_home).setOnClickListener(v -> openTab(HomeActivity.class));

        // Figma: profile shortcuts.
        findViewById(R.id.profile_library).setOnClickListener(v -> openTab(ThuVienBoThe.class));
        findViewById(R.id.profile_history).setOnClickListener(v -> openTab(LichSuTraCuu.class));
        findViewById(R.id.profile_language).setOnClickListener(v ->
                startActivity(new Intent(this, NgonNguVaDongBo.class)));

        // Figma: bottom navigation.
        findViewById(R.id.profile_tab_library).setOnClickListener(v -> openTab(ThuVienBoThe.class));
        findViewById(R.id.profile_tab_scan).setOnClickListener(v -> openTab(NhanDienVanBan.class));
        findViewById(R.id.profile_tab_history).setOnClickListener(v -> openTab(LichSuTraCuu.class));
        findViewById(R.id.profile_logout).setOnClickListener(v -> onAccountRow());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfile();
        AvatarStore.load(this, findViewById(R.id.profile_avatar));
    }

    private void refreshProfile() {
        TextView name = findViewById(R.id.profile_name);
        TextView subtitle = findViewById(R.id.profile_subtitle);
        TextView sync = findViewById(R.id.profile_sync);
        TextView accountLabel = findViewById(R.id.profile_logout_label);
        ImageView accountIcon = findViewById(R.id.profile_logout_icon);

        if (!isSignedIn()) {
            name.setText(guestName());
            subtitle.setText("Dữ liệu được lưu trên thiết bị");
            sync.setText("Đăng nhập để đồng bộ →");
            sync.setTextColor(Color.rgb(52, 116, 84));
            accountLabel.setText("Đăng nhập");
            accountIcon.setImageResource(R.drawable.ic_user_round);
            return;
        }

        name.setText(getSharedPreferences("auth", MODE_PRIVATE)
                .getString("display_name", "Người học"));
        subtitle.setText(getSharedPreferences("auth", MODE_PRIVATE).getString("email", ""));
        sync.setText("Tài khoản của bạn");
        sync.setTextColor(Color.rgb(117, 128, 120));
        accountLabel.setText("Đăng xuất");
        accountIcon.setImageResource(R.drawable.ic_logout);

        AuthApi.authenticated(this, "GET", "/api/profile", null, (status, body) -> {
            if (status == 401) {
                getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
                refreshProfile();
                return;
            }
            if (status != 200) {
                AppDialog.message(this, "Không tải được hồ sơ",
                        body.optString("error", "Hãy thử lại."));
                return;
            }
            JSONObject user = body.optJSONObject("user");
            if (user == null) return;
            String displayName = user.optString("display_name", "Người học");
            name.setText(displayName);
            subtitle.setText(user.optString("email", ""));
            getSharedPreferences("auth", MODE_PRIVATE).edit()
                    .putString("display_name", displayName)
                    .putString("email", user.optString("email", ""))
                    .putString("user_id", user.optString("id"))
                    .apply();
        });
    }

    /** Bottom navigation behaves like the Figma prototype: replace the current tab. */
    private void openTab(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void changeDisplayName() {
        String initial = ((TextView) findViewById(R.id.profile_name)).getText().toString();
        if (!isSignedIn()) {
            AppDialog.text(this, "Đổi tên hiển thị",
                    "Tên này chỉ lưu trên thiết bị của bạn.", initial,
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

        AppDialog.text(this, "Đổi tên hiển thị", "Tên này sẽ hiển thị trên trang cá nhân.",
                initial, (newName, prompt) -> {
                    if (!validName(newName, prompt)) return;
                    prompt.setBusy(true);
                    JSONObject request = new JSONObject();
                    try { request.put("displayName", newName); }
                    catch (Exception ignored) { }
                    AuthApi.authenticated(this, "PATCH", "/api/profile", request, (status, body) -> {
                        prompt.setBusy(false);
                        if (status == 200) {
                            getSharedPreferences("auth", MODE_PRIVATE).edit()
                                    .putString("display_name", newName).apply();
                            refreshProfile();
                            prompt.dismiss();
                            AppDialog.message(this, "Đã đổi tên hiển thị",
                                    "Tên mới đã được lưu vào tài khoản của bạn.");
                        } else {
                            prompt.showError(body.optString("error", "Không đổi được tên."));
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
        if (!isSignedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        AppDialog.show(this, "Đăng xuất?",
                "Bạn sẽ cần đăng nhập lại để sử dụng trang cá nhân.",
                "Đăng xuất", () -> {
                    getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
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

    private boolean isSignedIn() {
        return !getSharedPreferences("auth", MODE_PRIVATE)
                .getString("token", "")
                .isEmpty();
    }

    private String guestName() {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(KEY_GUEST_NAME, null);
        return saved == null || saved.trim().isEmpty() ? DEFAULT_GUEST_NAME : saved;
    }
}
