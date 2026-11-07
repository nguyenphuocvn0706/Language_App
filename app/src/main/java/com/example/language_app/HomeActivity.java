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
    }
}
