package com.example.language_app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Thông báo ngắn cùng màu với giao diện, không dùng Toast hệ thống. */
public final class AppNotice {
    private static final String TAG = "language_app_notice";
    private static final String PREFS = "app_notice";
    private static final String PENDING = "pending";

    private AppNotice() { }

    public static void show(Activity activity, int messageId) {
        show(activity, activity.getString(messageId));
    }

    public static void show(Activity activity, String message) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        activity.runOnUiThread(() -> display(activity, message));
    }

    /** Dùng khi màn hiện tại sắp đóng, để thông báo hiện trên màn quay về. */
    public static void showNext(Context context, String message) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(PENDING, message).apply();
    }

    public static void showPending(Activity activity) {
        String message = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(PENDING, "");
        if (message.isEmpty()) return;
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(PENDING).apply();
        show(activity, message);
    }

    private static void display(Activity activity, String message) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        String lower = message.toLowerCase(java.util.Locale.ROOT);
        boolean warning = lower.contains("không") || lower.contains("chưa")
                || lower.contains("lỗi") || lower.startsWith("vui lòng")
                || lower.startsWith("tên bộ thẻ");
        boolean loading = lower.startsWith("đang ");
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        View previous = decor.findViewWithTag(TAG);
        if (previous != null) decor.removeView(previous);

        LinearLayout row = new LinearLayout(activity);
        row.setTag(TAG);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(activity, 15), dp(activity, 12),
                dp(activity, 18), dp(activity, 12));
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(248, 248, 243));
        background.setCornerRadius(dp(activity, 18));
        background.setStroke(dp(activity, 1), Color.rgb(222, 231, 218));
        row.setBackground(background);
        row.setElevation(dp(activity, 12));

        TextView mark = new TextView(activity);
        mark.setText(warning ? "!" : loading ? "…" : "✓");
        mark.setGravity(Gravity.CENTER);
        mark.setTextSize(17);
        mark.setTypeface(null, Typeface.BOLD);
        mark.setTextColor(Color.WHITE);
        GradientDrawable circle = new GradientDrawable();
        circle.setColor(warning ? Color.rgb(185, 75, 75) : Color.rgb(52, 116, 84));
        circle.setCornerRadius(dp(activity, 17));
        mark.setBackground(circle);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                dp(activity, 34), dp(activity, 34));
        markParams.rightMargin = dp(activity, 12);
        row.addView(mark, markParams);

        TextView label = new TextView(activity);
        label.setText(message);
        label.setTextColor(Color.rgb(35, 61, 50));
        label.setTextSize(14);
        label.setMaxLines(3);
        row.addView(label, new LinearLayout.LayoutParams(-2, -2));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                -2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        params.leftMargin = dp(activity, 24);
        params.rightMargin = dp(activity, 24);
        params.bottomMargin = dp(activity, 82);
        decor.addView(row, params);
        row.setAlpha(0f);
        row.setTranslationY(dp(activity, 12));
        row.animate().alpha(1f).translationY(0f).setDuration(180).start();
        row.postDelayed(() -> {
            if (row.getParent() == null) return;
            row.animate().alpha(0f).translationY(dp(activity, 12))
                    .setDuration(180).withEndAction(() -> {
                        if (row.getParent() == decor) decor.removeView(row);
                    }).start();
        }, 2600);
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
