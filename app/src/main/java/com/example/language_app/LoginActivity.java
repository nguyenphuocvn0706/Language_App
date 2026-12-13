package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.AccountDataSwitcher;
import com.example.language_app.data.ReadingProgressStore;
import com.example.language_app.data.ListeningProgressStore;
import com.example.language_app.data.SyncManager;
import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.ThuVienBoThe;
import com.example.language_app.utils.AuthGate;

import org.json.JSONObject;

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
            Intent register = new Intent(this, RegisterActivity.class);
            register.putExtra(AuthGate.EXTRA_RETURN_TO,
                    getIntent().getStringExtra(AuthGate.EXTRA_RETURN_TO));
            startActivity(register);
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

            JSONObject request = new JSONObject();
            try { request.put("email", email); request.put("password", password); }
            catch (Exception ignored) { }
            AuthApi.post(this, "/api/auth/login", request, (status, body) -> {
                loginButton.setEnabled(true);
                if (status == 200) {
                    String userId = body.optJSONObject("user") == null ? ""
                            : body.optJSONObject("user").optString("id");
                    if (!AccountDataSwitcher.switchTo(this, userId)) {
                        AppDialog.message(this, "Không chuyển được tài khoản",
                                "Không lưu được dữ liệu trên máy. Hãy thử đăng nhập lại.");
                        return;
                    }
                    getSharedPreferences("auth", MODE_PRIVATE).edit()
                            .putString("token", body.optString("token"))
                            .putString("email", email)
                            .putString("user_id", userId)
                            .putString("display_name", body.optJSONObject("user") == null ? "Người học"
                                    : body.optJSONObject("user").optString("displayName", "Người học"))
                            .apply();
                    ReadingProgressStore.sync(this, null);
                    ListeningProgressStore.sync(this, null);
                    loadAccountDataAfterLogin(loginButton);
                } else {
                    AppDialog.message(this, "Đăng nhập không thành công",
                            body.optString("error", "Hãy thử lại."));
                }
            });
        });
    }

    private void loadAccountDataAfterLogin(View loginButton) {
        if (SyncManager.accountMismatch(this)) {
            AppDialog.show(this, "Dữ liệu thuộc tài khoản khác",
                    "Dữ liệu trên máy đã gắn với tài khoản khác nên app không tự đồng bộ. "
                            + "Dữ liệu trên máy vẫn được giữ nguyên.",
                    "Vào ứng dụng", this::openHome, null, false);
            return;
        }

        boolean hasLocalData = !new LocalCardRepository(this).allForSync().isEmpty();
        if (!hasLocalData) {
            for (DeckStore.Deck deck : DeckStore.allForSync(this)) {
                if (deck.updatedAt > 1L || deck.deletedAt > 0L
                        || !"seed-everyday".equals(deck.id)
                        && !"seed-travel".equals(deck.id)
                        && !"seed-work".equals(deck.id)) {
                    hasLocalData = true;
                    break;
                }
            }
        }
        if (SyncManager.needsBinding(this) && hasLocalData) {
            loginButton.setEnabled(true);
            String email = getSharedPreferences("auth", MODE_PRIVATE).getString("email", "tài khoản này");
            AppDialog.show(this, "Gắn dữ liệu với tài khoản?",
                    "Máy này có bộ thẻ hoặc từ riêng. Đồng bộ sẽ gộp dữ liệu trên máy với " + email + ".",
                    "Đồng bộ", () -> syncAfterLogin(loginButton),
                    "Để sau", this::openHome, false);
            return;
        }
        syncAfterLogin(loginButton);
    }

    private void syncAfterLogin(View loginButton) {
        loginButton.setEnabled(false);
        SyncManager.sync(this, (success, message) -> {
            loginButton.setEnabled(true);
            if (success) {
                openHome();
            } else {
                AppDialog.show(this, "Chưa tải được dữ liệu tài khoản",
                        message + " Dữ liệu trên máy vẫn được giữ nguyên; bạn có thể đồng bộ lại sau.",
                        "Vào ứng dụng", this::openHome, null, false);
            }
        });
    }

    private void openHome() {
        Class<?> destination = HomeActivity.class;
        if (!getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            String target = getIntent().getStringExtra(AuthGate.EXTRA_RETURN_TO);
            if (ProfileActivity.class.getName().equals(target)) destination = ProfileActivity.class;
            else if (ThuVienBoThe.class.getName().equals(target)) destination = ThuVienBoThe.class;
            else if (LichSuTraCuu.class.getName().equals(target)) destination = LichSuTraCuu.class;
        }
        startActivity(new Intent(this, destination));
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
