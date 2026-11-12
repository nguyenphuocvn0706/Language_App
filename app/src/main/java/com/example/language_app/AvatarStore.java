package com.example.language_app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;


import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

final class AvatarStore {
    private static final String PREFS = "profile_settings";

    private AvatarStore() { }

    private static String accountKey(Context context) {
        // Tài khoản backend dùng ID PostgreSQL; ảnh hiện lưu cục bộ trên thiết bị.
        String backendId = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("user_id", "");
        if (!backendId.isEmpty()) return "avatar_backend_" + backendId;
        return "avatar_guest";
    }

    static boolean load(Context context, ImageView imageView) {
        imageView.setImageDrawable(null);
        String key = accountKey(context);
        if (key == null) return false;
        String path = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("avatar_file_" + key, null);
        if (path != null) {
            Bitmap bitmap = BitmapFactory.decodeFile(path);
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap);
                return true;
            }
        }

        // Support an avatar chosen before the cropping screen was added.
        String oldUri = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(key, null);
        if (oldUri != null) {
            try {
                imageView.setImageURI(Uri.parse(oldUri));
                return imageView.getDrawable() != null;
            } catch (RuntimeException ignored) {
                imageView.setImageDrawable(null);
            }
        }
        return false;
    }

    static void save(Context context, Bitmap bitmap) throws IOException {
        String key = accountKey(context);
        String safeName = key.replaceAll("[^a-zA-Z0-9_-]", "_");
        File file = new File(context.getFilesDir(), safeName + ".png");
        try (FileOutputStream output = new FileOutputStream(file)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw new IOException("Không thể lưu ảnh đại diện");
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("avatar_file_" + key, file.getAbsolutePath()).apply();
    }

    static void deleteForUser(Context context, String uid) {
        String key = "avatar_" + uid;
        String path = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("avatar_file_" + key, null);
        if (path != null) new File(path).delete();
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove("avatar_file_" + key)
                .remove(key)
                .apply();
    }
}
