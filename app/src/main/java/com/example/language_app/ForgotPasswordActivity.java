package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_forgot_password);

        EditText emailInput = findViewById(R.id.forgot_email);
        View sendButton = findViewById(R.id.rr7wkd1yatuo);
        boolean fromChangePassword = getIntent().getBooleanExtra("from_change_password", false);
        if (fromChangePassword) {
            emailInput.setText(getIntent().getStringExtra("account_email"));
            emailInput.setEnabled(false);
        }

        // Nút quay lại Đăng nhập.
        findViewById(R.id.rye4h78q2bro)
                .setOnClickListener(v -> finish());
        findViewById(R.id.r1bpmujyuive)
                .setOnClickListener(v -> finish());

        sendButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("Vui lòng nhập email hợp lệ");
                return;
            }

            sendButton.setEnabled(false);

            FirebaseAuth.getInstance()
                    .sendPasswordResetEmail(email)
                    .addOnCompleteListener(this, task -> {
                        sendButton.setEnabled(true);

                        if (task.isSuccessful()) {
                            if (fromChangePassword) {
                                FirebaseAuth.getInstance().signOut();
                            }
                            AppDialog.show(this, "Kiểm tra email",
                                    "Chúng tôi đã gửi liên kết đặt lại mật khẩu đến email của bạn. Vui lòng kiểm tra hòm thư (bao gồm cả thư rác/Spam).",
                                    "Về Đăng nhập", () -> {
                                        if (fromChangePassword) {
                                            Intent intent = new Intent(this, LoginActivity.class);
                                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                            startActivity(intent);
                                        } else {
                                            finish();
                                        }
                                    }, null, false);
                        } else {
                            AppDialog.message(this, "Không gửi được email",
                                    "Hãy kiểm tra kết nối mạng rồi thử lại.");
                        }
                    });
        });
    }
}
