package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import java.io.File;

public class HomeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_home);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            getSharedPreferences("profile_settings", MODE_PRIVATE).edit()
                    .remove("guest_display_name")
                    .remove("avatar_guest")
                    .remove("avatar_file_avatar_guest")
                    .apply();
            new File(getFilesDir(), "avatar_guest.png").delete();
        }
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
        findViewById(R.id.rt3469uxsr2).setOnClickListener(v -> openCardLibrary());
        findViewById(R.id.rws2ga7cbm7).setOnClickListener(v -> openCardLibrary());
        findViewById(R.id.r8f9abrhl2k).setOnClickListener(v -> openCardLibrary());
        findViewById(R.id.rt585stvgec).setOnClickListener(v -> showComingSoon("Quét ảnh"));
        findViewById(R.id.recwu6dhemii).setOnClickListener(v -> showComingSoon("Lịch sử"));
    }

    private void openCardLibrary() {
        startActivity(new Intent(this, ThuVienBoThe.class));
    }

    private void showComingSoon(String feature) {
        AppDialog.message(this, "Sắp ra mắt",
                "Tính năng " + feature + " đang được hoàn thiện.");
    }
}
