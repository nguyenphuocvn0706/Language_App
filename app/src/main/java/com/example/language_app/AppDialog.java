package com.example.language_app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class AppDialog {
    public interface PasswordAction {
        void onConfirm(String password, PasswordPrompt prompt);
    }

    public interface TextAction {
        void onConfirm(String value, PasswordPrompt prompt);
    }

    public static final class PasswordPrompt {
        private final Dialog dialog;
        private final TextView confirm;
        private final TextView cancel;
        private final TextView error;

        PasswordPrompt(Dialog dialog, TextView confirm, TextView cancel, TextView error) {
            this.dialog = dialog;
            this.confirm = confirm;
            this.cancel = cancel;
            this.error = error;
        }

        void setBusy(boolean busy) {
            confirm.setEnabled(!busy);
            confirm.setAlpha(busy ? 0.5f : 1f);
            cancel.setEnabled(!busy);
            cancel.setAlpha(busy ? 0.5f : 1f);
            dialog.setCancelable(!busy);
        }

        void showError(String message) {
            error.setText(message);
            error.setVisibility(View.VISIBLE);
        }

        void dismiss() { dialog.dismiss(); }
    }

    private AppDialog() { }

    public static void message(Activity activity, String title, String message) {
        show(activity, title, message, "Đã hiểu", null, null, false);
    }

    public static void show(Activity activity, String title, String message,
                     String positiveText, Runnable onPositive,
                     String negativeText, boolean destructive) {
        show(activity, title, message, positiveText, onPositive,
                negativeText, null, destructive);
    }

    public static void show(Activity activity, String title, String message,
                     String positiveText, Runnable onPositive,
                     String negativeText, Runnable onNegative, boolean destructive) {
        Dialog dialog = new Dialog(activity);
        dialog.setCancelable(onPositive == null || (negativeText != null && onNegative == null));
        LinearLayout card = card(activity, title, message);
        LinearLayout actions = actions(activity);
        if (negativeText != null) {
            TextView cancel = button(activity, negativeText, false, false);
            actions.addView(cancel, buttonParams());
            cancel.setOnClickListener(v -> {
                dialog.dismiss();
                if (onNegative != null) onNegative.run();
            });
        }
        TextView confirm = button(activity, positiveText, true, destructive);
        actions.addView(confirm, buttonParams());
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (onPositive != null) onPositive.run();
        });
        card.addView(actions);
        display(activity, dialog, card);
    }

    public static void password(Activity activity, String title, String message,
                         String confirmText, PasswordAction action) {
        Dialog dialog = new Dialog(activity);
        LinearLayout card = card(activity, title, message);
        FrameLayout passwordField = new FrameLayout(activity);
        passwordField.setBackground(shape(activity, Color.WHITE, 12, Color.rgb(227, 231, 221)));
        EditText input = new EditText(activity);
        input.setHint("Mật khẩu hiện tại");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setSingleLine(true);
        input.setTextColor(Color.rgb(35, 61, 50));
        input.setTextSize(15);
        input.setPadding(dp(activity, 14), 0, dp(activity, 54), 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        passwordField.addView(input, new FrameLayout.LayoutParams(-1, -1));
        ImageView eye = new ImageView(activity);
        eye.setImageResource(R.drawable.ic_password_visibility);
        eye.setPadding(dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
        FrameLayout.LayoutParams eyeParams = new FrameLayout.LayoutParams(
                dp(activity, 48), -1, Gravity.END);
        passwordField.addView(eye, eyeParams);
        PasswordVisibility.bind(input, eye);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, dp(activity, 54));
        inputParams.topMargin = dp(activity, 22);
        card.addView(passwordField, inputParams);

        TextView error = new TextView(activity);
        error.setTextColor(Color.rgb(185, 75, 75));
        error.setTextSize(13);
        error.setVisibility(View.GONE);
        LinearLayout.LayoutParams errorParams = new LinearLayout.LayoutParams(-1, -2);
        errorParams.topMargin = dp(activity, 8);
        card.addView(error, errorParams);

        LinearLayout actions = actions(activity);
        TextView cancel = button(activity, "Hủy", false, false);
        TextView confirm = button(activity, confirmText, true, true);
        actions.addView(cancel, buttonParams());
        actions.addView(confirm, buttonParams());
        card.addView(actions);
        PasswordPrompt prompt = new PasswordPrompt(dialog, confirm, cancel, error);
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            String password = input.getText().toString();
            if (password.isEmpty()) {
                prompt.showError("Vui lòng nhập mật khẩu hiện tại");
            } else {
                error.setVisibility(View.GONE);
                action.onConfirm(password, prompt);
            }
        });
        display(activity, dialog, card);
    }

    public static void text(Activity activity, String title, String message, String initial,
                     TextAction action) {
        Dialog dialog = new Dialog(activity);
        LinearLayout card = card(activity, title, message);
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setText(initial);
        input.selectAll();
        input.setTextColor(Color.rgb(35, 61, 50));
        input.setTextSize(15);
        input.setPadding(dp(activity, 14), 0, dp(activity, 14), 0);
        input.setBackground(shape(activity, Color.WHITE, 12, Color.rgb(227, 231, 221)));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, dp(activity, 54));
        inputParams.topMargin = dp(activity, 22);
        card.addView(input, inputParams);

        TextView error = new TextView(activity);
        error.setTextColor(Color.rgb(185, 75, 75));
        error.setTextSize(13);
        error.setVisibility(View.GONE);
        LinearLayout.LayoutParams errorParams = new LinearLayout.LayoutParams(-1, -2);
        errorParams.topMargin = dp(activity, 8);
        card.addView(error, errorParams);

        LinearLayout actions = actions(activity);
        TextView cancel = button(activity, "Hủy", false, false);
        TextView confirm = button(activity, "Lưu", true, false);
        actions.addView(cancel, buttonParams());
        actions.addView(confirm, buttonParams());
        card.addView(actions);
        PasswordPrompt prompt = new PasswordPrompt(dialog, confirm, cancel, error);
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> action.onConfirm(input.getText().toString().trim(), prompt));
        display(activity, dialog, card);
    }

    private static LinearLayout card(Activity activity, String title, String message) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(activity, 24), dp(activity, 24), dp(activity, 24), dp(activity, 20));
        card.setBackground(shape(activity, Color.WHITE, 22, Color.rgb(227, 231, 221)));
        TextView heading = new TextView(activity);
        heading.setText(title);
        heading.setTextColor(Color.rgb(35, 61, 50));
        heading.setTextSize(20);
        heading.setTypeface(null, Typeface.BOLD);
        card.addView(heading);
        TextView detail = new TextView(activity);
        detail.setText(message);
        detail.setTextColor(Color.rgb(117, 128, 120));
        detail.setTextSize(14);
        detail.setLineSpacing(dp(activity, 3), 1f);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(activity, 10);
        card.addView(detail, detailParams);
        return card;
    }

    private static LinearLayout actions(Activity activity) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(activity, 48));
        params.topMargin = dp(activity, 24);
        row.setLayoutParams(params);
        return row;
    }

    private static LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1f);
        params.setMargins(3, 0, 3, 0);
        return params;
    }

    private static TextView button(Activity activity, String label,
                                   boolean filled, boolean destructive) {
        TextView view = new TextView(activity);
        view.setText(label);
        view.setGravity(Gravity.CENTER);
        view.setTextSize(14);
        view.setTypeface(null, Typeface.BOLD);
        view.setClickable(true);
        view.setFocusable(true);
        view.setTextColor(filled ? Color.WHITE : Color.rgb(52, 116, 84));
        int color = destructive ? Color.rgb(185, 75, 75) : Color.rgb(52, 116, 84);
        view.setBackground(shape(activity, filled ? color : Color.rgb(232, 240, 223), 12, 0));
        return view;
    }

    private static GradientDrawable shape(Activity activity, int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(activity, radius));
        if (stroke != 0) drawable.setStroke(dp(activity, 1), stroke);
        return drawable;
    }

    private static void display(Activity activity, Dialog dialog, View content) {
        dialog.setContentView(content);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = Math.min(activity.getResources().getDisplayMetrics().widthPixels
                    - dp(activity, 40), dp(activity, 420));
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            params.dimAmount = 0.45f;
            window.setAttributes(params);
        }
        dialog.show();
        if (window != null) window.setLayout(Math.min(
                activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 40),
                dp(activity, 420)), WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
