package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;

import java.io.File;

public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_home);

        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            getSharedPreferences("profile_settings", MODE_PRIVATE).edit()
                    .remove("guest_display_name")
                    .remove("avatar_guest")
                    .remove("avatar_file_avatar_guest")
                    .apply();
            new File(getFilesDir(), "avatar_guest.png").delete();
        }

        bindNavigation();
    }

    /**
     * Gắn sự kiện cho thanh điều hướng dưới và các thẻ chức năng chính.
     * Dùng chung một helper để tránh lặp code và tránh NullPointerException.
     */
    private void bindNavigation() {
        // Thanh điều hướng dưới.
        openOnClick(R.id.rt3469uxsr2, ThuVienBoThe.class);   // Thẻ từ
        openOnClick(R.id.rt585stvgec, NhanDienVanBan.class);  // Quét ảnh
        openOnClick(R.id.recwu6dhemii, LichSuTraCuu.class);  // Lịch sử

        // Thẻ chức năng trên trang chủ.
        openOnClick(R.id.rws2ga7cbm7, ThuVienBoThe.class);   // Xem bộ thẻ
        openOnClick(R.id.r9rd5lh7xvyr, NhanDienVanBan.class); // Quét ảnh

        // Cá nhân: yêu cầu đăng nhập.
        openOnClick(R.id.rxuil1b4j7nn, this::openProfile);
    }

    private void openOnClick(int viewId, Class<?> target) {
        openOnClick(viewId, () -> openScreen(target));
    }

    private void openOnClick(int viewId, Runnable action) {
        View view = findViewById(viewId);
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }

    private void openScreen(Class<?> target) {
        startActivity(new Intent(this, target));
    }

    private void openProfile() {
        if (!getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            startActivity(new Intent(this, ProfileActivity.class));
            return;
        }
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            AppDialog.show(this, "Cần đăng nhập",
                    "Hãy đăng nhập để sử dụng trang cá nhân và lưu thông tin của bạn.",
                    "Đăng nhập", () -> startActivity(new Intent(this, LoginActivity.class)),
                    "Để sau", false);
        } else {
            startActivity(new Intent(this, ProfileActivity.class));
        }
    }
}
