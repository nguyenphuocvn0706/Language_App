package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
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
                Toast.makeText(this, "Hãy đồng ý với điều khoản",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            registerButton.setEnabled(false);

            FirebaseAuth.getInstance()
                    .createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user =
                                    FirebaseAuth.getInstance().getCurrentUser();

                            if (user == null) {
                                registerButton.setEnabled(true);
                                Toast.makeText(this,
                                        "Không lấy được tài khoản vừa tạo",
                                        Toast.LENGTH_LONG).show();
                                return;
                            }

                            sendVerificationEmail(user, email, registerButton);
                        } else {
                            registerButton.setEnabled(true);
                            String error = task.getException() == null
                                    ? "Không thể tạo tài khoản"
                                    : task.getException().getMessage();
                            Toast.makeText(this, error, Toast.LENGTH_LONG).show();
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

                        new AlertDialog.Builder(this)
                                .setTitle("Kiểm tra email")
                                .setMessage("Đã gửi liên kết xác minh đến "
                                        + email
                                        + ". Hãy mở email và nhấn liên kết "
                                        + "để xác nhận tài khoản.")
                                .setPositiveButton("Đến Đăng nhập",
                                        (dialog, which) -> openLogin())
                                .setCancelable(false)
                                .show();
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("Chưa gửi được email")
                                .setMessage("Tài khoản đã được tạo, nhưng email "
                                        + "xác minh chưa gửi thành công. "
                                        + "Hãy kiểm tra mạng và thử lại.")
                                .setPositiveButton("Thử lại",
                                        (dialog, which) ->
                                                sendVerificationEmail(
                                                        user, email, registerButton))
                                .setNegativeButton("Để sau", (dialog, which) -> {
                                    FirebaseAuth.getInstance().signOut();
                                    openLogin();
                                })
                                .setCancelable(false)
                                .show();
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