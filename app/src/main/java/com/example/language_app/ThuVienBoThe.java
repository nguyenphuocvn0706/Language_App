package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ThuVienBoThe extends AppCompatActivity {

    private static final String TAG = "ThuVienBoThe";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thu_vien_bo_the);

        View button1 = findViewById(R.id.rjyzt2195tx);
        button1.setOnClickListener(v -> Log.d(TAG, "Pressed"));

        View button2 = findViewById(R.id.rpg71aeylobb);
        button2.setOnClickListener(v -> Log.d(TAG, "Pressed"));

        View button3 = findViewById(R.id.rn2i41jefjv);
        button3.setOnClickListener(v -> Log.d(TAG, "Pressed"));

        findViewById(R.id.r947dwq3op88).setOnClickListener(v -> openHome());
        findViewById(R.id.rg7f5my8hnlk).setOnClickListener(v -> showComingSoon("Quét ảnh"));
        findViewById(R.id.r90oitkzmzsh).setOnClickListener(v -> showComingSoon("Lịch sử"));
        findViewById(R.id.rb2mov3vy4gt).setOnClickListener(v -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                AppDialog.show(this, "Cần đăng nhập",
                        "Hãy đăng nhập để sử dụng trang cá nhân và lưu thông tin của bạn.",
                        "Đăng nhập", () -> startActivity(new Intent(this, LoginActivity.class)),
                        "Để sau", false);
            } else {
                startActivity(new Intent(this, ProfileActivity.class));
            }
        });
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    private void showComingSoon(String feature) {
        AppDialog.message(this, "Sắp ra mắt",
                "Tính năng " + feature + " đang được hoàn thiện.");
    }
}
