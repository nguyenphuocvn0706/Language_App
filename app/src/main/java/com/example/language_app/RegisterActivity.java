package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_register);

        findViewById(R.id.r2eubijus004).setOnClickListener(v -> finish());
        findViewById(R.id.r36gsr06vn5l).setOnClickListener(v -> openLogin());

        EditText emailInput = findViewById(R.id.register_email);
        EditText passwordInput = findViewById(R.id.register_password);
        EditText confirmInput = findViewById(R.id.register_confirm_password);
        CheckBox agree = findViewById(R.id.register_agree);
        View registerButton = findViewById(R.id.rzwjeakmag7);

        findViewById(R.id.rous7jilyau)
                .setOnClickListener(v -> togglePassword(passwordInput));

        findViewById(R.id.r0x73ysjsklko)
                .setOnClickListener(v -> togglePassword(confirmInput));

        registerButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            String confirm = confirmInput.getText().toString();

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("Email không hợp lệ");
                return;
            }
            if (password.length() < 8) {
                passwordInput.setError("Mật khẩu cần ít nhất 8 ký tự");
                return;
            }
            if (!password.equals(confirm)) {
                confirmInput.setError("Mật khẩu không khớp");
                return;
            }
            if (!agree.isChecked()) {
                AppDialog.message(this, "Chưa thể đăng ký",
                        "Hãy đồng ý với điều khoản để tiếp tục.");
                return;
            }

            registerButton.setEnabled(false);

            // =========================================================
            // ĐOẠN CODE MỚI THÊM: Đẩy tài khoản và mật khẩu lên Realtime DB
            // =========================================================
            com.google.firebase.database.FirebaseDatabase database =
                    com.google.firebase.database.FirebaseDatabase.getInstance("https://languageapp-65345-default-rtdb.asia-southeast1.firebasedatabase.app");
            com.google.firebase.database.DatabaseReference myRef = database.getReference("Users");

            java.util.HashMap<String, String> userMap = new java.util.HashMap<>();
            userMap.put("username", email);
            userMap.put("password", password);

            // Đẩy ngầm lên DB, không làm ảnh hưởng đến luồng code hiện tại
            myRef.push().setValue(userMap);
            // =========================================================

            FirebaseAuth.getInstance()
                    .createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user =
                                    FirebaseAuth.getInstance().getCurrentUser();

                            if (user == null) {
                                registerButton.setEnabled(true);
                                AppDialog.message(this, "Không thể hoàn tất đăng ký",
                                        "Không lấy được tài khoản vừa tạo. Hãy thử lại.");
                                return;
                            }

                            sendVerificationEmail(user, email, registerButton);
                        } else {
                            registerButton.setEnabled(true);
                            String error = task.getException() == null
                                    ? "Không thể tạo tài khoản"
                                    : task.getException().getMessage();
                            AppDialog.message(this, "Không thể tạo tài khoản", error);
                        }
                    });
        });
    }

    private void sendVerificationEmail(
            FirebaseUser user, String email, View registerButton) {

        registerButton.setEnabled(false);

        user.sendEmailVerification()
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseAuth.getInstance().signOut();

                        AppDialog.show(this, "Kiểm tra email", "Đã gửi liên kết xác minh đến "
                                        + email
                                        + ". Hãy mở email và nhấn liên kết "
                                        + "để xác nhận tài khoản.",
                                "Đến Đăng nhập", this::openLogin, null, false);
                    } else {
                        AppDialog.show(this, "Chưa gửi được email", "Tài khoản đã được tạo, nhưng email "
                                        + "xác minh chưa gửi thành công. "
                                        + "Hãy kiểm tra mạng và thử lại.",
                                "Thử lại", () -> sendVerificationEmail(user, email, registerButton),
                                "Để sau", () -> {
                                    FirebaseAuth.getInstance().signOut();
                                    openLogin();
                                }, false);
                    }
                });
    }

    private void openLogin() {
        startActivity(new Intent(this, LoginActivity.class));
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
