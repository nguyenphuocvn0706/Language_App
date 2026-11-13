package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;

public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_home);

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

        // Cá nhân: dùng được không cần tài khoản.
        openOnClick(R.id.rxuil1b4j7nn, ProfileActivity.class);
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
}
