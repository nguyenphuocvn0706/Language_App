package com.example.language_app;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_forgot_password);

        EditText emailInput = findViewById(R.id.forgot_email);
        View sendButton = findViewById(R.id.rr7wkd1yatuo);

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
                            new AlertDialog.Builder(this)
                                    .setTitle("Kiểm tra email")
                                    .setMessage("Chúng tôi đã gửi liên kết đặt lại mật khẩu đến email của bạn. Vui lòng kiểm tra hòm thư (bao gồm cả thư rác/Spam).")
                                    .setPositiveButton("Về Đăng nhập",
                                            (dialog, which) -> finish())
                                    .setCancelable(false)
                                    .show();
                        } else {
                            Toast.makeText(this,
                                    "Chưa gửi được email. Hãy kiểm tra mạng rồi thử lại.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }
}