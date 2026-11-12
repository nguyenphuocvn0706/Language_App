package com.example.language_app;

import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.EditText;

final class PasswordVisibility {
    static void bind(EditText field, View button) {
        button.setContentDescription("Hiện mật khẩu");
        button.setOnClickListener(v -> {
            int cursor = field.getSelectionStart();
            boolean hidden = field.getTransformationMethod() instanceof PasswordTransformationMethod;
            field.setTransformationMethod(hidden ? null : PasswordTransformationMethod.getInstance());
            field.setSelection(Math.max(0, Math.min(cursor, field.length())));
            button.setContentDescription(hidden ? "Ẩn mật khẩu" : "Hiện mật khẩu");
        });
    }

    private PasswordVisibility() { }
}
