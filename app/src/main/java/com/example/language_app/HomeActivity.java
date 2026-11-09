package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_home);
        findViewById(R.id.rxuil1b4j7nn).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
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
