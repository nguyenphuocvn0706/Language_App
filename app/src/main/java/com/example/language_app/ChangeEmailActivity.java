package com.example.language_app;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangeEmailActivity extends AppCompatActivity {
    @Override
    protected void onResume() {
        super.onResume();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            user.reload().addOnSuccessListener(ignored ->
                    ((TextView) findViewById(R.id.change_email_current)).setText(user.getEmail()));
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        setContentView(R.layout.screen_change_email);

        TextView currentEmail = findViewById(R.id.change_email_current);
        currentEmail.setText(user.getEmail());
        EditText newEmailInput = findViewById(R.id.change_email_new);
        EditText passwordInput = findViewById(R.id.change_email_password);
        View sendButton = findViewById(R.id.change_email_send);
        findViewById(R.id.change_email_back).setOnClickListener(v -> finish());

        sendButton.setOnClickListener(v -> {
            String oldEmail = user.getEmail();
            String newEmail = newEmailInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            if (oldEmail == null || oldEmail.isEmpty()) {
                AppDialog.message(this, "Không thể đổi email", "Tài khoản này không có email.");
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                newEmailInput.setError("Email mới không hợp lệ");
                return;
            }
            if (newEmail.equalsIgnoreCase(oldEmail)) {
                newEmailInput.setError("Email mới phải khác email hiện tại");
                return;
            }
            if (password.isEmpty()) {
                passwordInput.setError("Nhập mật khẩu hiện tại");
                return;
            }

            sendButton.setEnabled(false);
            user.reauthenticate(EmailAuthProvider.getCredential(oldEmail, password))
                    .addOnCompleteListener(this, authTask -> {
                        if (!authTask.isSuccessful()) {
                            sendButton.setEnabled(true);
                            passwordInput.setError("Mật khẩu không đúng hoặc phiên đăng nhập đã hết hạn");
                            return;
                        }
                        user.verifyBeforeUpdateEmail(newEmail)
                                .addOnCompleteListener(this, emailTask -> {
                                    sendButton.setEnabled(true);
                                    if (emailTask.isSuccessful()) {
                                        passwordInput.setText("");
                                        AppDialog.show(this, "Kiểm tra email mới",
                                                "Chúng tôi đã gửi liên kết xác minh đến "
                                                        + newEmail + ". Mở email và nhấn liên kết để hoàn tất đổi email. Email hiện tại vẫn dùng được cho đến khi xác minh.",
                                                "Đã hiểu", this::finish, null, false);
                                    } else {
                                        AppDialog.message(this, "Không gửi được email",
                                                "Email có thể đã được sử dụng hoặc hãy thử lại sau.");
                                    }
                                });
                    });
        });
    }
}
