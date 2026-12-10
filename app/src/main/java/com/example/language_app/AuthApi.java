package com.example.language_app;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import org.json.JSONObject;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AuthApi {
    private static final String BASE_URL = "https://language-app.malaysiawest.cloudapp.azure.com";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    public interface Callback { void onResult(int status, JSONObject body); }

    static void post(Activity activity, String path, JSONObject request, Callback callback) {
        request(activity, "POST", path, request, false, callback);
    }

    public static void authenticated(Activity activity, String method, String path,
                              JSONObject request, Callback callback) {
        request(activity, method, path, request, true, callback);
    }

    private static void request(Activity activity, String method, String path,
                                JSONObject request, boolean withToken, Callback callback) {
        if (Build.VERSION.SDK_INT >= 37 &&
                activity.checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK")
                        != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(
                    new String[]{"android.permission.ACCESS_LOCAL_NETWORK"}, 12037);
            JSONObject body = new JSONObject();
            try {
                body.put("error", "Hãy cho phép truy cập mạng cục bộ, rồi nhấn lại nút.");
            } catch (Exception ignored) { }
            callback.onResult(0, body);
            return;
        }
        EXECUTOR.execute(() -> {
            int status = 0;
            JSONObject body = new JSONObject();
            try {
                HttpURLConnection connection = (HttpURLConnection)
                        new URL(BASE_URL + path).openConnection();
                connection.setRequestMethod("PATCH".equals(method) ? "POST" : method);
                if ("PATCH".equals(method)) {
                    connection.setRequestProperty("X-HTTP-Method-Override", "PATCH");
                }
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(30000);
                if (withToken) {
                    String token = activity.getSharedPreferences("auth", Activity.MODE_PRIVATE)
                            .getString("token", "");
                    connection.setRequestProperty("Authorization", "Bearer " + token);
                }
                if (request != null) {
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    try (var output = connection.getOutputStream()) {
                        output.write(request.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
                status = connection.getResponseCode();
                InputStream stream = status < 400
                        ? connection.getInputStream() : connection.getErrorStream();
                if (stream != null) {
                    try (stream) {
                        body = new JSONObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                    }
                }
                connection.disconnect();
            } catch (Exception error) {
                Log.e("AuthApi", method + " " + path + " failed", error);
                String message = "Không kết nối được máy chủ";
                if ((activity.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                    message += " (" + error.getClass().getSimpleName() + ": "
                            + error.getMessage() + ")";
                }
                try { body.put("error", message); }
                catch (Exception ignoredAgain) { }
            }
            int finalStatus = status;
            JSONObject finalBody = body;
            activity.runOnUiThread(() -> callback.onResult(finalStatus, finalBody));
        });
    }

    private AuthApi() { }
}
