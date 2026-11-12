package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ChangePasswordActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.screen_change_password);
        EditText oldInput = findViewById(R.id.change_password_old);
        EditText newInput = findViewById(R.id.change_password_new);
        EditText confirmInput = findViewById(R.id.change_password_confirm);
        PasswordVisibility.bind(oldInput, findViewById(R.id.change_password_old_eye));
        PasswordVisibility.bind(newInput, findViewById(R.id.change_password_new_eye));
        PasswordVisibility.bind(confirmInput, findViewById(R.id.change_password_confirm_eye));
        View saveButton = findViewById(R.id.change_password_save);
        findViewById(R.id.change_password_back).setOnClickListener(v -> finish());
        findViewById(R.id.change_password_forgot).setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPasswordActivity.class);
            intent.putExtra("account_email", getSharedPreferences("auth", MODE_PRIVATE)
                    .getString("email", ""));
            startActivity(intent);
        });

        saveButton.setOnClickListener(v -> {
            String oldPassword = oldInput.getText().toString();
            String newPassword = newInput.getText().toString();
            String confirmPassword = confirmInput.getText().toString();
            if (oldPassword.isEmpty()) {
                oldInput.setError("Nhập mật khẩu hiện tại");
                return;
            }
            if (newPassword.length() < 8) {
                newInput.setError("Mật khẩu mới cần ít nhất 8 ký tự");
                return;
            }
            if (newPassword.equals(oldPassword)) {
                newInput.setError("Mật khẩu mới phải khác mật khẩu hiện tại");
                return;
            }
            if (!newPassword.equals(confirmPassword)) {
                confirmInput.setError("Mật khẩu nhập lại không khớp");
                return;
            }
            saveButton.setEnabled(false);
            JSONObject request = new JSONObject();
            try {
                request.put("currentPassword", oldPassword);
                request.put("newPassword", newPassword);
                request.put("confirmPassword", confirmPassword);
            } catch (Exception ignored) { }
            AuthApi.authenticated(this, "PATCH", "/api/profile/password", request,
                    (status, body) -> {
                        saveButton.setEnabled(true);
                        oldInput.setText("");
                        newInput.setText("");
                        confirmInput.setText("");
                        if (status == 200) {
                            AppDialog.show(this, "Đã đổi mật khẩu",
                                    "Mật khẩu mới đã được lưu.",
                                    "Tiếp tục", this::finish, null, false);
                        } else {
                            AppDialog.message(this, "Không đổi được mật khẩu",
                                    body.optString("error", "Hãy thử lại."));
                        }
                    });
        });
    }
}
