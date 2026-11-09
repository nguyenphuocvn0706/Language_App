package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NgonNguVaDongBo;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class ProfileActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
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
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                AppDialog.message(this, "Cần đăng nhập", "Hãy đăng nhập để sử dụng trang cá nhân.");
                return;
            }
            AppDialog.show(this, "Đăng xuất?",
                    "Bạn sẽ cần đăng nhập lại để sử dụng trang cá nhân.",
                    "Đăng xuất", () -> {
                        FirebaseAuth.getInstance().signOut();
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    }, "Hủy", false);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        refreshProfile();
        AvatarStore.load(this, findViewById(R.id.profile_avatar));
        user.reload()
                .addOnSuccessListener(ignored -> refreshProfile())
                .addOnFailureListener(ignored -> { /* giữ dữ liệu đang hiển thị nếu mất mạng */ });
    }

    private void refreshProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        TextView name = findViewById(R.id.profile_name);
        TextView subtitle = findViewById(R.id.profile_subtitle);
        TextView sync = findViewById(R.id.profile_sync);
        if (user == null) return;
        String displayName = user.getDisplayName();
        name.setText(displayName == null || displayName.trim().isEmpty()
                ? "Người học" : displayName);
        subtitle.setText(user.getEmail() == null ? "Tài khoản đã đăng nhập" : user.getEmail());
        sync.setText("Tài khoản của bạn");
    }

    /** Bottom navigation behaves like the Figma prototype: replace the current tab. */
    private void openTab(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void changeDisplayName() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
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
}
