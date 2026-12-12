package com.example.language_app.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.example.language_app.LoginActivity;

/** Chuyển khách tới đăng nhập trước khi mở các tab cần tài khoản. */
public final class AuthGate {
    public static final String EXTRA_RETURN_TO = "com.example.language_app.RETURN_TO";

    private AuthGate() { }

    public static boolean requireAccount(Activity activity) {
        String token = activity.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("token", "");
        String userId = activity.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("user_id", "");
        if (token != null && !token.isEmpty() && userId != null && !userId.isEmpty()) {
            return true;
        }
        Intent login = new Intent(activity, LoginActivity.class);
        login.putExtra(EXTRA_RETURN_TO, activity.getClass().getName());
        activity.startActivity(login);
        activity.finish();
        return false;
    }
}
