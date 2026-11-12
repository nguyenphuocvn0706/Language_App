package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class VerifyChangeEmailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            finish();
            return;
        }
        String newEmail = getIntent().getStringExtra("new_email");
        if (newEmail == null || newEmail.isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.screen_verify_code);
        findViewById(R.id.verify_back).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.verify_header)).setText("Đổi email");
        ((TextView) findViewById(R.id.verify_title)).setText("Xác minh email mới");
        ((TextView) findViewById(R.id.verify_description)).setText(
                "Nhập mã đã gửi đến email mới. Email hiện tại vẫn dùng được cho đến khi xác minh.");
        ((TextView) findViewById(R.id.verify_email)).setText(newEmail);
        EditText codeInput = findViewById(R.id.verify_code);
        Button verify = findViewById(R.id.verify_submit);
        verify.setText("Xác minh email mới");
        Button resend = findViewById(R.id.verify_resend);
        resend.setText("Nhập lại để gửi mã");

        verify.setOnClickListener(v -> {
            String code = codeInput.getText().toString().trim();
            if (!code.matches("\\d{6}")) {
                codeInput.setError("Nhập đúng 6 chữ số");
                return;
            }
            JSONObject request = new JSONObject();
            try { request.put("code", code); } catch (Exception ignored) { }
            verify.setEnabled(false);
            AuthApi.authenticated(this, "POST", "/api/profile/email/verify", request,
                    (status, body) -> {
                        verify.setEnabled(true);
                        if (status == 200) {
                            JSONObject user = body.optJSONObject("user");
                            String savedEmail = user == null ? newEmail
                                    : user.optString("email", newEmail);
                            getSharedPreferences("auth", MODE_PRIVATE).edit()
                                    .putString("email", savedEmail).apply();
                            AppDialog.show(this, "Đã đổi email",
                                    "Email mới đã được xác minh và lưu vào tài khoản.",
                                    "Tiếp tục", () -> {
                                        startActivity(new Intent(this, SettingsActivity.class));
                                        finish();
                                    }, null, false);
                        } else {
                            AppDialog.message(this, "Chưa xác minh được",
                                    body.optString("error", "Hãy thử lại."));
                        }
                    });
        });
        resend.setOnClickListener(v -> {
            startActivity(new Intent(this, ChangeEmailActivity.class));
            finish();
        });
    }
}
