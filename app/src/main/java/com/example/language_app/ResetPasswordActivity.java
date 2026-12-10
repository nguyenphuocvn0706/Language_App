package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ResetPasswordActivity extends AppCompatActivity {
    private static final long RESEND_WAIT_MS = 60_000L;
    private CountDownTimer resendTimer;
    private long lastCodeRequestAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final String email = getIntent().getStringExtra("email");
        if (email == null || email.isEmpty()) {
            finish();
            return;
        }

        setContentView(R.layout.screen_verify_code);
        findViewById(R.id.verify_back).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.verify_header)).setText("Quên mật khẩu");
        ((TextView) findViewById(R.id.verify_title)).setText("Đặt lại mật khẩu");
        ((TextView) findViewById(R.id.verify_description)).setText(
                "Nhập mã trong email và tạo mật khẩu mới cho tài khoản của bạn.");
        ((TextView) findViewById(R.id.verify_email)).setText(email);
        findViewById(R.id.verify_password_fields).setVisibility(View.VISIBLE);
        EditText codeInput = findViewById(R.id.verify_code);
        EditText passwordInput = findViewById(R.id.verify_password);
        EditText confirmInput = findViewById(R.id.verify_confirm_password);
        PasswordVisibility.bind(passwordInput, findViewById(R.id.verify_password_eye));
        PasswordVisibility.bind(confirmInput, findViewById(R.id.verify_confirm_password_eye));
        Button resetButton = findViewById(R.id.verify_submit);
        resetButton.setText("Đặt lại mật khẩu");
        Button resendButton = findViewById(R.id.verify_resend);
        lastCodeRequestAt = savedInstanceState == null
                ? getIntent().getLongExtra("code_sent_at_elapsed", 0L)
                : savedInstanceState.getLong("last_code_request_at", 0L);
        long remaining = RESEND_WAIT_MS - (SystemClock.elapsedRealtime() - lastCodeRequestAt);
        if (lastCodeRequestAt > 0 && remaining > 0) startResendCooldown(resendButton, remaining);

        resetButton.setOnClickListener(v -> {
            String code = codeInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            String confirm = confirmInput.getText().toString();
            if (!code.matches("\\d{6}")) {
                codeInput.setError("Nhập đúng 6 chữ số");
                return;
            }
            if (password.length() < 8) {
                passwordInput.setError("Mật khẩu cần ít nhất 8 ký tự");
                return;
            }
            if (!password.equals(confirm)) {
                confirmInput.setError("Mật khẩu nhập lại không khớp");
                return;
            }
            JSONObject request = new JSONObject();
            try {
                request.put("email", email);
                request.put("code", code);
                request.put("newPassword", password);
                request.put("confirmPassword", confirm);
            } catch (Exception ignored) { }
            resetButton.setEnabled(false);
            AuthApi.post(this, "/api/auth/reset-password", request, (status, body) -> {
                resetButton.setEnabled(true);
                if (status == 200) {
                    getSharedPreferences("auth", MODE_PRIVATE).edit().clear().apply();
                    AppDialog.show(this, "Đã đặt lại mật khẩu",
                            "Hãy đăng nhập bằng mật khẩu mới.",
                            "Đăng nhập", () -> {
                                Intent intent = new Intent(this, LoginActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                            }, null, false);
                } else {
                    AppDialog.message(this, "Không đặt lại được mật khẩu",
                            body.optString("error", "Hãy thử lại."));
                }
            });
        });
        resendButton.setOnClickListener(v -> {
            resendButton.setEnabled(false);
            JSONObject request = new JSONObject();
            try { request.put("email", email); } catch (Exception ignored) { }
            AuthApi.post(this, "/api/auth/forgot-password", request, (status, body) -> {
                if (status == 200) {
                    lastCodeRequestAt = SystemClock.elapsedRealtime();
                    startResendCooldown(resendButton, RESEND_WAIT_MS);
                } else {
                    resendButton.setEnabled(true);
                }
                AppDialog.message(this, status == 200 ? "Đã xử lý yêu cầu" : "Chưa gửi được mã",
                        body.optString(status == 200 ? "message" : "error", "Hãy thử lại."));
            });
        });
    }

    private void startResendCooldown(Button button, long durationMs) {
        if (resendTimer != null) resendTimer.cancel();
        button.setEnabled(false);
        resendTimer = new CountDownTimer(durationMs, 1000L) {
            @Override public void onTick(long remaining) {
                button.setText("Gửi lại mã sau " + ((remaining + 999) / 1000) + "s");
            }

            @Override public void onFinish() {
                button.setText("Gửi lại mã");
                button.setEnabled(true);
            }
        }.start();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong("last_code_request_at", lastCodeRequestAt);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (resendTimer != null) resendTimer.cancel();
        super.onDestroy();
    }
}
