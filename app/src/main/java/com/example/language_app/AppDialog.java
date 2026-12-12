package com.example.language_app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.InputFilter;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

public final class AppDialog {
    public interface PasswordAction {
        void onConfirm(String password, PasswordPrompt prompt);
    }

    public interface TextAction {
        void onConfirm(String value, PasswordPrompt prompt);
    }

    public interface SelectionAction {
        void onSelect(int index);
    }

    public interface MultilineAction {
        void onConfirm(String value);
    }

    public interface TimeAction {
        void onConfirm(int hour, int minute);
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

    /** Cùng một bảng tùy chọn cho thư viện bộ thẻ và trang cá nhân. */
    public static void syncOptions(Activity activity, String status, boolean wifiOnly,
                                   java.util.function.Consumer<Boolean> onWifiChanged,
                                   Runnable onSync) {
        Dialog dialog = new Dialog(activity);
        LinearLayout card = card(activity, "Đồng bộ tài khoản",
                "Bộ thẻ và từ đã lưu được gửi lên tài khoản và tải về thiết bị này.");

        TextView state = new TextView(activity);
        state.setText(status);
        state.setTextColor(Color.rgb(35, 61, 50));
        state.setTextSize(13);
        state.setLineSpacing(dp(activity, 3), 1f);
        state.setPadding(dp(activity, 14), dp(activity, 13),
                dp(activity, 14), dp(activity, 13));
        state.setBackground(shape(activity, Color.rgb(232, 240, 223), 14, 0));
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(-1, -2);
        stateParams.topMargin = dp(activity, 20);
        card.addView(state, stateParams);

        LinearLayout option = new LinearLayout(activity);
        option.setGravity(Gravity.CENTER_VERTICAL);
        option.setPadding(dp(activity, 4), dp(activity, 16),
                dp(activity, 4), dp(activity, 8));
        option.setClickable(true);
        option.setFocusable(true);
        TextView wifiLabel = new TextView(activity);
        wifiLabel.setText("Chỉ đồng bộ qua Wi-Fi");
        wifiLabel.setTextColor(Color.rgb(35, 61, 50));
        wifiLabel.setTextSize(14);
        wifiLabel.setTypeface(null, Typeface.BOLD);
        option.addView(wifiLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView toggle = new ImageView(activity);
        toggle.setImageResource(wifiOnly
                ? R.drawable.ic_lang_toggle_on : R.drawable.ic_lang_toggle_off);
        option.addView(toggle, new LinearLayout.LayoutParams(
                dp(activity, 43), dp(activity, 26)));
        final boolean[] wifiState = {wifiOnly};
        option.setOnClickListener(v -> {
            wifiState[0] = !wifiState[0];
            toggle.setImageResource(wifiState[0]
                    ? R.drawable.ic_lang_toggle_on : R.drawable.ic_lang_toggle_off);
            onWifiChanged.accept(wifiState[0]);
        });
        card.addView(option);

        LinearLayout actions = actions(activity);
        TextView cancel = button(activity, "Đóng", false, false);
        TextView confirm = button(activity, "Đồng bộ ngay", true, false);
        actions.addView(cancel, buttonParams());
        actions.addView(confirm, buttonParams());
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            onSync.run();
        });
        card.addView(actions);
        display(activity, dialog, card);
    }

    public static void select(Activity activity, String title, String[] items,
                              SelectionAction action) {
        Dialog dialog = new Dialog(activity);
        LinearLayout card = card(activity, title, "Chọn một mục trong danh sách.");
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        LinearLayout choices = new LinearLayout(activity);
        choices.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            TextView item = new TextView(activity);
            item.setText(items[i]);
            item.setTextColor(Color.rgb(35, 61, 50));
            item.setTextSize(15);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(activity, 16), 0, dp(activity, 16), 0);
            item.setBackground(shape(activity, Color.rgb(248, 248, 243), 12,
                    Color.rgb(227, 231, 221)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(activity, 52));
            params.topMargin = dp(activity, 8);
            choices.addView(item, params);
            item.setOnClickListener(v -> {
                dialog.dismiss();
                action.onSelect(index);
            });
        }
        scroll.addView(choices);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                -1, dp(activity, Math.min(items.length * 60, 300)));
        scrollParams.topMargin = dp(activity, 12);
        card.addView(scroll, scrollParams);
        TextView close = button(activity, "Đóng", false, false);
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(-1, dp(activity, 48));
        closeParams.topMargin = dp(activity, 18);
        card.addView(close, closeParams);
        close.setOnClickListener(v -> dialog.dismiss());
        display(activity, dialog, card);
    }

    public static void time(Activity activity, String title, int hour, int minute,
                            TimeAction action) {
        Dialog dialog = new Dialog(activity);
        LinearLayout card = card(activity, title, "Chọn giờ bạn muốn được nhắc học mỗi ngày.");
        TimePicker picker = new TimePicker(activity);
        picker.setIs24HourView(true);
        picker.setHour(hour);
        picker.setMinute(minute);
        LinearLayout.LayoutParams pickerParams = new LinearLayout.LayoutParams(-1, -2);
        pickerParams.topMargin = dp(activity, 12);
        card.addView(picker, pickerParams);
        LinearLayout actions = actions(activity);
        TextView cancel = button(activity, "Hủy", false, false);
        TextView confirm = button(activity, "Lưu giờ nhắc", true, false);
        actions.addView(cancel, buttonParams());
        actions.addView(confirm, buttonParams());
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            int selectedHour = picker.getHour();
            int selectedMinute = picker.getMinute();
            dialog.dismiss();
            action.onConfirm(selectedHour, selectedMinute);
        });
        card.addView(actions);
        display(activity, dialog, card);
    }

    public static void multiline(Activity activity, String title, String hint,
                                 int maxLength, String confirmText, MultilineAction action) {
        Dialog dialog = new Dialog(activity);
        LinearLayout card = card(activity, title, "Dán hoặc gõ đoạn văn tiếng Anh để dịch.");

        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setHintTextColor(Color.rgb(117, 128, 120));
        input.setTextColor(Color.rgb(35, 61, 50));
        input.setTextSize(15);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        input.setMinLines(6);
        input.setMaxLines(10);
        input.setPadding(dp(activity, 16), dp(activity, 14),
                dp(activity, 16), dp(activity, 14));
        input.setBackground(shape(activity, Color.WHITE, 14,
                Color.rgb(222, 231, 218)));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                -1, dp(activity, 190));
        inputParams.topMargin = dp(activity, 18);
        card.addView(input, inputParams);

        TextView counter = new TextView(activity);
        counter.setText("0/" + maxLength);
        counter.setTextSize(12);
        counter.setTextColor(Color.rgb(117, 128, 120));
        counter.setGravity(Gravity.END);
        LinearLayout.LayoutParams counterParams = new LinearLayout.LayoutParams(-1, -2);
        counterParams.topMargin = dp(activity, 6);
        card.addView(counter, counterParams);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                counter.setText(s.length() + "/" + maxLength);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        TextView error = new TextView(activity);
        error.setTextColor(Color.rgb(185, 75, 75));
        error.setTextSize(13);
        error.setVisibility(View.GONE);
        LinearLayout.LayoutParams errorParams = new LinearLayout.LayoutParams(-1, -2);
        errorParams.topMargin = dp(activity, 8);
        card.addView(error, errorParams);

        LinearLayout actions = actions(activity);
        TextView cancel = button(activity, "Hủy", false, false);
        TextView confirm = button(activity, confirmText, true, false);
        actions.addView(cancel, buttonParams());
        actions.addView(confirm, buttonParams());
        card.addView(actions);
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                error.setText("Vui lòng nhập văn bản trước khi dịch.");
                error.setVisibility(View.VISIBLE);
                input.requestFocus();
                return;
            }
            dialog.dismiss();
            action.onConfirm(value);
        });
        display(activity, dialog, card);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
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
        card.setPadding(dp(activity, 24), dp(activity, 24), dp(activity, 24), dp(activity, 22));
        card.setBackground(shape(activity, Color.rgb(248, 248, 243), 24,
                Color.rgb(222, 231, 218)));
        View accent = new View(activity);
        accent.setBackground(shape(activity, Color.rgb(52, 116, 84), 3, 0));
        LinearLayout.LayoutParams accentParams = new LinearLayout.LayoutParams(
                dp(activity, 36), dp(activity, 4));
        accentParams.bottomMargin = dp(activity, 18);
        card.addView(accent, accentParams);
        TextView heading = new TextView(activity);
        heading.setText(title);
        heading.setTextColor(Color.rgb(35, 61, 50));
        heading.setTextSize(20);
        heading.setTypeface(null, Typeface.BOLD);
        card.addView(heading);
        TextView detail = new TextView(activity);
        detail.setText(message);
        detail.setTextColor(Color.rgb(96, 112, 101));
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
