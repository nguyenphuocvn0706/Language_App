package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.language_app.utils.AuthGate;
import org.json.JSONObject;

public class VerifyEmailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String email = getIntent().getStringExtra("email");
        if (email == null) email = "";
        final String accountEmail = email;

        setContentView(R.layout.screen_verify_code);
        findViewById(R.id.verify_back).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.verify_header)).setText("Đăng ký");
        ((TextView) findViewById(R.id.verify_title)).setText("Xác minh email của bạn");
        ((TextView) findViewById(R.id.verify_email)).setText(accountEmail);
        EditText codeInput = findViewById(R.id.verify_code);
        Button verify = findViewById(R.id.verify_submit);
        verify.setText("Xác minh email");
        Button resend = findViewById(R.id.verify_resend);

        verify.setOnClickListener(v -> {
            String code = codeInput.getText().toString().trim();
            if (!code.matches("\\d{6}")) {
                codeInput.setError("Nhập đúng 6 chữ số");
                return;
            }
            verify.setEnabled(false);
            JSONObject request = new JSONObject();
            try { request.put("email", accountEmail); request.put("code", code); }
            catch (Exception ignored) { }
            AuthApi.post(this, "/api/auth/verify-email", request, (status, body) -> {
                verify.setEnabled(true);
                if (status == 200) {
                    AppDialog.show(this, "Xác minh thành công",
                            "Bạn có thể đăng nhập bằng tài khoản vừa tạo.",
                            "Đến Đăng nhập", () -> {
                                Intent login = new Intent(this, LoginActivity.class);
                                login.putExtra(AuthGate.EXTRA_RETURN_TO,
                                        getIntent().getStringExtra(AuthGate.EXTRA_RETURN_TO));
                                startActivity(login);
                                finish();
                            }, null, false);
                } else {
                    AppDialog.message(this, "Chưa xác minh được",
                            body.optString("error", "Hãy thử lại."));
                }
            });
        });
        resend.setOnClickListener(v -> {
            resend.setEnabled(false);
            JSONObject request = new JSONObject();
            try { request.put("email", accountEmail); } catch (Exception ignored) { }
            AuthApi.post(this, "/api/auth/resend-verification", request, (status, body) -> {
                resend.setEnabled(true);
                AppDialog.message(this, status == 200 ? "Đã xử lý" : "Chưa gửi được",
                        body.optString(status == 200 ? "message" : "error", "Hãy thử lại."));
            });
        });
    }
}
