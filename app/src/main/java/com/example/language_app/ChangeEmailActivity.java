package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ChangeEmailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.screen_change_email);
        TextView currentEmail = findViewById(R.id.change_email_current);
        currentEmail.setText(getSharedPreferences("auth", MODE_PRIVATE).getString("email", ""));
        EditText newEmailInput = findViewById(R.id.change_email_new);
        EditText passwordInput = findViewById(R.id.change_email_password);
        PasswordVisibility.bind(passwordInput, findViewById(R.id.change_email_password_eye));
        View sendButton = findViewById(R.id.change_email_send);
        findViewById(R.id.change_email_back).setOnClickListener(v -> finish());

        sendButton.setOnClickListener(v -> {
            String newEmail = newEmailInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                newEmailInput.setError("Email mới không hợp lệ");
                return;
            }
            if (password.isEmpty()) {
                passwordInput.setError("Nhập mật khẩu hiện tại");
                return;
            }
            sendButton.setEnabled(false);
            JSONObject request = new JSONObject();
            try { request.put("newEmail", newEmail); request.put("currentPassword", password); }
            catch (Exception ignored) { }
            AuthApi.authenticated(this, "PATCH", "/api/profile/email", request, (status, body) -> {
                sendButton.setEnabled(true);
                passwordInput.setText("");
                if (status == 200) {
                    Intent intent = new Intent(this, VerifyChangeEmailActivity.class);
                    intent.putExtra("new_email", newEmail);
                    startActivity(intent);
                    finish();
                } else {
                    AppDialog.message(this, "Không đổi được email",
                            body.optString("error", "Hãy thử lại."));
                }
            });
        });
    }
}
