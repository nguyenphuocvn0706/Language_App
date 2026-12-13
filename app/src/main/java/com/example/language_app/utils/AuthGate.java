package com.example.language_app.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.example.language_app.LoginActivity;
import com.example.language_app.AppDialog;

/** Chuyển khách tới đăng nhập trước khi mở các tab cần tài khoản. */
public final class AuthGate {
    public static final String EXTRA_RETURN_TO = "com.example.language_app.RETURN_TO";

    private AuthGate() { }

    public static boolean isSignedIn(Context context) {
        String token = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("token", "");
        String userId = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("user_id", "");
        return token != null && !token.isEmpty() && userId != null && !userId.isEmpty();
    }

    public static boolean requireForSave(Activity activity) {
        if (isSignedIn(activity)) return true;
        AppDialog.show(activity, "Cần đăng nhập",
                "Đăng nhập để lưu từ vào bộ thẻ của bạn.",
                "Đăng nhập", () -> activity.startActivity(new Intent(activity, LoginActivity.class)),
                "Để sau", false);
        return false;
    }

    public static boolean requireAccount(Activity activity) {
        if (isSignedIn(activity)) return true;
        Intent login = new Intent(activity, LoginActivity.class);
        login.putExtra(EXTRA_RETURN_TO, activity.getClass().getName());
        activity.startActivity(login);
        activity.finish();
        return false;
    }
}
