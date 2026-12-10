package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ForgotPasswordActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_forgot_password);
        EditText emailInput = findViewById(R.id.forgot_email);
        View sendButton = findViewById(R.id.rr7wkd1yatuo);
        String accountEmail = getIntent().getStringExtra("account_email");
        if (accountEmail != null) emailInput.setText(accountEmail);

        findViewById(R.id.rye4h78q2bro).setOnClickListener(v -> finish());
        findViewById(R.id.r1bpmujyuive).setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("Vui lòng nhập email hợp lệ");
                return;
            }
            sendButton.setEnabled(false);
            JSONObject request = new JSONObject();
            try { request.put("email", email); } catch (Exception ignored) { }
            AuthApi.post(this, "/api/auth/forgot-password", request, (status, body) -> {
                sendButton.setEnabled(true);
                if (status == 200) {
                    Intent intent = new Intent(this, ResetPasswordActivity.class);
                    intent.putExtra("email", email);
                    intent.putExtra("code_sent_at_elapsed", SystemClock.elapsedRealtime());
                    startActivity(intent);
                } else {
                    AppDialog.message(this, "Không gửi được mã",
                            body.optString("error", "Hãy thử lại."));
                }
            });
        });
    }
}
