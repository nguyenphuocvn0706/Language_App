package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NgonNguVaDongBo;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;
import org.json.JSONObject;

public class ProfileActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.screen_profile);

        findViewById(R.id.profile_settings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.profile_edit_name).setOnClickListener(v -> changeDisplayName());
        findViewById(R.id.profile_avatar).setOnClickListener(v ->
                startActivity(new Intent(this, AvatarActivity.class)));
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
        findViewById(R.id.profile_logout).setOnClickListener(v -> {
            AppDialog.show(this, "Đăng xuất?",
                    "Bạn sẽ cần đăng nhập lại để sử dụng trang cá nhân.",
                    "Đăng xuất", () -> {
                        getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    }, "Hủy", false);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            finish();
            return;
        }
        refreshProfile();
        AvatarStore.load(this, findViewById(R.id.profile_avatar));
    }

    private void refreshProfile() {
        TextView name = findViewById(R.id.profile_name);
        TextView subtitle = findViewById(R.id.profile_subtitle);
        TextView sync = findViewById(R.id.profile_sync);
        name.setText(getSharedPreferences("auth", MODE_PRIVATE)
                .getString("display_name", "Người học"));
        subtitle.setText(getSharedPreferences("auth", MODE_PRIVATE).getString("email", ""));
        sync.setText("Tài khoản của bạn");
        AuthApi.authenticated(this, "GET", "/api/profile", null, (status, body) -> {
            if (status == 401) {
                getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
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
        AppDialog.text(this, "Đổi tên hiển thị", "Tên này sẽ hiển thị trên trang cá nhân.",
                initial, (newName, prompt) -> {
                    if (newName.isEmpty()) {
                        prompt.showError("Vui lòng nhập tên.");
                        return;
                    }
                    if (newName.length() > 40) {
                        prompt.showError("Tên chỉ được tối đa 40 ký tự.");
                        return;
                    }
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
}
