package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;
import com.example.language_app.data.AccountDataSwitcher;
import org.json.JSONObject;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.screen_settings);

        findViewById(R.id.settings_back).setOnClickListener(v -> finish());
        findViewById(R.id.settings_home).setOnClickListener(v -> openTab(HomeActivity.class));
        findViewById(R.id.settings_profile).setOnClickListener(v -> finish());
        findViewById(R.id.settings_change_password).setOnClickListener(v ->
                startActivity(new Intent(this, ChangePasswordActivity.class)));
        findViewById(R.id.settings_change_email).setOnClickListener(v ->
                startActivity(new Intent(this, ChangeEmailActivity.class)));
        findViewById(R.id.settings_logout).setOnClickListener(v -> confirmLogout());
        findViewById(R.id.settings_delete_account).setOnClickListener(v -> confirmDeleteAccount());

        // Figma: bottom navigation.
        findViewById(R.id.settings_tab_library).setOnClickListener(v -> openTab(ThuVienBoThe.class));
        findViewById(R.id.settings_tab_scan).setOnClickListener(v -> openTab(NhanDienVanBan.class));
        findViewById(R.id.settings_tab_history).setOnClickListener(v -> openTab(LichSuTraCuu.class));
    }

    /** Bottom navigation behaves like the Figma prototype: replace the current tab. */
    private void openTab(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            finish();
            return;
        }
        refreshProfileHeader();
        AvatarStore.load(this, findViewById(R.id.settings_avatar));
    }

    private void refreshProfileHeader() {
        TextView name = findViewById(R.id.settings_name);
        TextView subtitle = findViewById(R.id.settings_subtitle);
        name.setText(getSharedPreferences("auth", MODE_PRIVATE)
                .getString("display_name", "Người học"));
        subtitle.setText(getSharedPreferences("auth", MODE_PRIVATE).getString("email", ""));
        AuthApi.authenticated(this, "GET", "/api/profile", null, (status, body) -> {
            if (status == 200 && body.optJSONObject("user") != null) {
                JSONObject user = body.optJSONObject("user");
                name.setText(user.optString("display_name", "Người học"));
                subtitle.setText(user.optString("email", ""));
                getSharedPreferences("auth", MODE_PRIVATE).edit()
                        .putString("display_name", user.optString("display_name", "Người học"))
                        .putString("email", user.optString("email", ""))
                        .apply();
            }
        });
    }

    private void confirmLogout() {
        AppDialog.show(this, "Đăng xuất?",
                "Bạn sẽ cần đăng nhập lại để sử dụng trang cá nhân.",
                "Đăng xuất", () -> {
                    if (!AccountDataSwitcher.logout(this)) {
                        AppDialog.message(this, "Không đăng xuất được",
                                "Không lưu được dữ liệu trên máy. Hãy thử lại.");
                        return;
                    }
                    getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
                    openWelcome();
                }, "Hủy", false);
    }

    private void confirmDeleteAccount() {
        AppDialog.password(this, "Xóa tài khoản vĩnh viễn?",
                "Tài khoản sẽ bị xóa và không thể hoàn tác. Nhập mật khẩu để xác nhận.",
                "Xóa tài khoản", (password, prompt) -> {
                    prompt.setBusy(true);
                    JSONObject request = new JSONObject();
                    try { request.put("currentPassword", password); }
                    catch (Exception ignored) { }
                    AuthApi.authenticated(this, "DELETE", "/api/profile", request,
                            (status, body) -> {
                                prompt.setBusy(false);
                                if (status == 200) {
                                    String userId = getSharedPreferences("auth", MODE_PRIVATE)
                                            .getString("user_id", "");
                                    AvatarStore.deleteForUser(this, "backend_" + userId);
                                    getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
                                    prompt.dismiss();
                                    AppDialog.show(this, "Đã xóa tài khoản",
                                            "Tài khoản của bạn đã được xóa.",
                                            "Tiếp tục", this::openWelcome, null, false);
                                } else {
                                    prompt.showError(body.optString("error", "Không xóa được tài khoản."));
                                }
                            });
                });
    }

    private void openWelcome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
