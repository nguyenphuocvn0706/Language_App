package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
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
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        refreshProfileHeader();
        AvatarStore.load(this, findViewById(R.id.settings_avatar));
        user.reload()
                .addOnSuccessListener(ignored -> refreshProfileHeader())
                .addOnFailureListener(ignored -> { /* giữ dữ liệu đang hiển thị nếu mất mạng */ });
    }

    private void refreshProfileHeader() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        TextView name = findViewById(R.id.settings_name);
        TextView subtitle = findViewById(R.id.settings_subtitle);
        if (user == null) return;
        String displayName = user.getDisplayName();
        name.setText(displayName == null || displayName.trim().isEmpty()
                ? "Người học" : displayName);
        subtitle.setText(user.getEmail() == null ? "Tài khoản đã đăng nhập" : user.getEmail());
    }

    private void confirmLogout() {
        AppDialog.show(this, "Đăng xuất?",
                "Bạn sẽ cần đăng nhập lại để sử dụng trang cá nhân.",
                "Đăng xuất", () -> {
                    FirebaseAuth.getInstance().signOut();
                    openWelcome();
                }, "Hủy", false);
    }

    private void confirmDeleteAccount() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String email = user.getEmail();
        if (email == null || email.isEmpty()) {
            AppDialog.message(this, "Không thể xóa tài khoản",
                    "Tài khoản này không có email để xác minh.");
            return;
        }

        AppDialog.password(this, "Xóa tài khoản vĩnh viễn?",
                "Tài khoản sẽ bị xóa khỏi Firebase và không thể hoàn tác. Nhập mật khẩu để xác nhận.",
                "Xóa tài khoản", (password, prompt) -> {
                    prompt.setBusy(true);
                    user.reauthenticate(EmailAuthProvider.getCredential(email, password))
                            .addOnCompleteListener(this, authTask -> {
                                if (!authTask.isSuccessful()) {
                                    prompt.setBusy(false);
                                    prompt.showError("Mật khẩu không đúng hoặc phiên đăng nhập đã hết hạn.");
                                    return;
                                }
                                user.delete().addOnCompleteListener(this, deleteTask -> {
                                    prompt.setBusy(false);
                                    if (deleteTask.isSuccessful()) {
                                        AvatarStore.deleteForUser(this, user.getUid());
                                        FirebaseAuth.getInstance().signOut();
                                        prompt.dismiss();
                                        AppDialog.show(this, "Đã xóa tài khoản",
                                                "Tài khoản của bạn đã được xóa. Bạn sẽ trở về màn hình chào mừng.",
                                                "Tiếp tục", this::openWelcome, null, false);
                                    } else {
                                        prompt.showError("Không xóa được tài khoản. Hãy thử lại.");
                                    }
                                });
                            });
                });
    }

    private void openWelcome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
