package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.utils.AuthGate;

import org.json.JSONObject;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_register);

        findViewById(R.id.r2eubijus004).setOnClickListener(v -> finish());
        findViewById(R.id.r36gsr06vn5l).setOnClickListener(v -> openLogin());

        EditText nameInput = findViewById(R.id.register_name);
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
            String displayName = nameInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            String confirm = confirmInput.getText().toString();

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("Email không hợp lệ");
                return;
            }
            if (displayName.isEmpty() || displayName.length() > 100) {
                nameInput.setError("Tên hiển thị phải có từ 1 đến 100 ký tự");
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
            JSONObject request = new JSONObject();
            try {
                request.put("email", email);
                request.put("password", password);
                request.put("displayName", displayName);
            } catch (Exception ignored) { }
            AuthApi.post(this, "/api/auth/register", request, (status, body) -> {
                registerButton.setEnabled(true);
                if (status == 201) {
                    Intent intent = new Intent(this, VerifyEmailActivity.class);
                    intent.putExtra("email", email);
                    intent.putExtra(AuthGate.EXTRA_RETURN_TO,
                            getIntent().getStringExtra(AuthGate.EXTRA_RETURN_TO));
                    startActivity(intent);
                    finish();
                } else {
                    AppDialog.message(this, "Không thể tạo tài khoản",
                            body.optString("error", "Hãy thử lại."));
                }
            });
        });
    }

    private void openLogin() {
        Intent login = new Intent(this, LoginActivity.class);
        login.putExtra(AuthGate.EXTRA_RETURN_TO,
                getIntent().getStringExtra(AuthGate.EXTRA_RETURN_TO));
        startActivity(login);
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
