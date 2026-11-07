package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        setContentView(R.layout.screen_change_password);

        EditText oldInput = findViewById(R.id.change_password_old);
        EditText newInput = findViewById(R.id.change_password_new);
        EditText confirmInput = findViewById(R.id.change_password_confirm);
        View saveButton = findViewById(R.id.change_password_save);
        findViewById(R.id.change_password_back).setOnClickListener(v -> finish());
        findViewById(R.id.change_password_forgot).setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPasswordActivity.class);
            intent.putExtra("from_change_password", true);
            if (user.getEmail() != null) intent.putExtra("account_email", user.getEmail());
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
            if (oldPassword.equals(newPassword)) {
                newInput.setError("Mật khẩu mới phải khác mật khẩu hiện tại");
                return;
            }
            if (!newPassword.equals(confirmPassword)) {
                confirmInput.setError("Mật khẩu nhập lại không khớp");
                return;
            }
            String email = user.getEmail();
            if (email == null || email.isEmpty()) {
                AppDialog.message(this, "Không thể đổi mật khẩu", "Tài khoản này không có email.");
                return;
            }

            saveButton.setEnabled(false);
            user.reauthenticate(EmailAuthProvider.getCredential(email, oldPassword))
                    .addOnCompleteListener(this, authTask -> {
                        if (!authTask.isSuccessful()) {
                            saveButton.setEnabled(true);
                            oldInput.setError("Mật khẩu hiện tại không đúng hoặc phiên đăng nhập đã hết hạn");
                            return;
                        }
                        user.updatePassword(newPassword).addOnCompleteListener(this, updateTask -> {
                            saveButton.setEnabled(true);
                            if (updateTask.isSuccessful()) {
                                AppDialog.show(this, "Đã đổi mật khẩu",
                                        "Bạn có thể tiếp tục sử dụng tài khoản trên thiết bị này.",
                                        "Tiếp tục", this::finish, null, false);
                            } else {
                                AppDialog.message(this, "Không thể đổi mật khẩu",
                                        "Hãy kiểm tra kết nối rồi thử lại.");
                            }
                        });
                    });
        });
    }
}
