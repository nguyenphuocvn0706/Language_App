package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_login);

        EditText emailInput = findViewById(R.id.login_email);
        EditText passwordInput = findViewById(R.id.login_password);
        View loginButton = findViewById(R.id.rduvr7yletj8);

        findViewById(R.id.r9lseagr6t0q)
                .setOnClickListener(v -> togglePassword(passwordInput));

        findViewById(R.id.r0fk0ra4gmm6g)
                .setOnClickListener(v -> finish());

        findViewById(R.id.ry2t3naeck0b)
                .setOnClickListener(v ->
                        startActivity(new Intent(this, ForgotPasswordActivity.class)));

        findViewById(R.id.rvy78dsskimh).setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });

        // Nút vào ứng dụng không cần tài khoản.
        findViewById(R.id.r636th1fjqun)
                .setOnClickListener(v -> openHome());

        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString();

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("Email không hợp lệ");
                return;
            }
            if (password.isEmpty()) {
                passwordInput.setError("Vui lòng nhập mật khẩu");
                return;
            }

            loginButton.setEnabled(false);

            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, signInTask -> {
                        if (!signInTask.isSuccessful()) {
                            loginButton.setEnabled(true);
                            Log.e("LoginActivity", "Firebase sign-in failed", signInTask.getException());
                            AppDialog.message(this, "Đăng nhập không thành công",
                                    "Email hoặc mật khẩu không đúng.");
                            return;
                        }

                        FirebaseUser user = auth.getCurrentUser();
                        if (user == null) {
                            loginButton.setEnabled(true);
                            auth.signOut();
                            AppDialog.message(this, "Không thể kiểm tra tài khoản",
                                    "Hãy thử đăng nhập lại.");
                            return;
                        }

                        // Cập nhật trạng thái nếu người dùng vừa xác minh trên email.
                        user.reload().addOnCompleteListener(this, reloadTask -> {
                            loginButton.setEnabled(true);

                            if (!reloadTask.isSuccessful()) {
                                auth.signOut();
                                Log.e("LoginActivity", "Firebase user reload failed", reloadTask.getException());
                                AppDialog.message(this, "Không thể kiểm tra email",
                                        "Hãy kiểm tra kết nối rồi thử lại.");
                                return;
                            }

                            if (!user.isEmailVerified()) {
                                auth.signOut();
                                AppDialog.message(this, "Email chưa được xác minh",
                                        "Hãy mở email, nhấn liên kết xác minh rồi đăng nhập lại.");
                                return;
                            }

                            UserProfileStore.sync(user).addOnCompleteListener(this, profileTask -> {
                                if (!profileTask.isSuccessful()) {
                                    Log.e("LoginActivity", "Profile sync failed", profileTask.getException());
                                }
                                openHome();
                            });
                        });
                    });
        });
    }

    private void openHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }

    private void togglePassword(EditText field) {
        int cursor = field.getSelectionStart();
        boolean hidden = field.getTransformationMethod()
                instanceof PasswordTransformationMethod;

        field.setTransformationMethod(
                hidden ? null : PasswordTransformationMethod.getInstance()
        );
        field.setSelection(Math.max(0, Math.min(cursor, field.length())));
    }
}

// Hồ sơ công khai cho các chức năng của ứng dụng; mật khẩu chỉ do Firebase Auth quản lý.
class UserProfileStore {
    private static final String DATABASE_URL =
            "https://languageapp-65345-default-rtdb.asia-southeast1.firebasedatabase.app";

    static Task<Void> sync(FirebaseUser user) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("uid", user.getUid());
        fields.put("email", user.getEmail() == null ? "" : user.getEmail());
        fields.put("displayName", user.getDisplayName() == null ? "" : user.getDisplayName());
        return FirebaseDatabase.getInstance(DATABASE_URL).getReference("users")
                .child(user.getUid()).updateChildren(fields);
    }
}
