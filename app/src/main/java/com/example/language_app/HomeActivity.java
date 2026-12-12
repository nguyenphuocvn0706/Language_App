package com.example.language_app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.example.language_app.data.SavedWords;
import com.example.language_app.data.GuestStudyProgress;
import com.example.language_app.data.StudyStatsStore;
import com.example.language_app.data.StudyReminderScheduler;
import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.LuyenNgheActivity;
import com.example.language_app.screens.LuyenNgheBaiActivity;
import com.example.language_app.screens.LuyenDocActivity;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.OnTheMatTu;
import com.example.language_app.screens.ThuVienBoThe;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;
import java.util.List;
import org.json.JSONObject;

/**
 * Màn hình Trang chủ: hiển thị lời chào + ngày thật, chuỗi ngày học (streak),
 * tiến độ phút học trong ngày và bộ thẻ có nhiều từ đến hạn ôn nhất.
 */
public class HomeActivity extends AppCompatActivity {

    private DeckStore.Deck featuredDeck;
    private int pendingReminderHour;
    private int pendingReminderMinute;
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) saveReminder(pendingReminderHour, pendingReminderMinute);
                else AppDialog.message(this, "Chưa bật được nhắc học",
                        "Hãy cho phép ứng dụng gửi thông báo trong cài đặt thiết bị.");
            });
    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private int progressRequest;
    private final Runnable progressRefresh = new Runnable() {
        @Override public void run() {
            refreshDailyStep();
            progressHandler.postDelayed(this, 30000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_home);

        bindNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboard();
        progressHandler.removeCallbacks(progressRefresh);
        progressHandler.postDelayed(progressRefresh, 30000);
    }

    @Override
    protected void onPause() {
        progressHandler.removeCallbacks(progressRefresh);
        progressRequest++;
        super.onPause();
    }

    private void bindNavigation() {
        // Thanh điều hướng dưới.
        openOnClick(R.id.rt3469uxsr2, ThuVienBoThe.class);   // Thẻ từ
        openOnClick(R.id.rt585stvgec, NhanDienVanBan.class);  // Quét ảnh
        openOnClick(R.id.recwu6dhemii, LichSuTraCuu.class);  // Lịch sử
        openOnClick(R.id.rxuil1b4j7nn, ProfileActivity.class); // Cá nhân

        // Thẻ chức năng trên trang chủ.
        openOnClick(R.id.rws2ga7cbm7, ThuVienBoThe.class);   // Xem bộ thẻ
        openOnClick(R.id.rbv5mv3hluoa, () -> openScan(false)); // Nút Quét ảnh trên banner
        openOnClick(R.id.r9rd5lh7xvyr, () -> openScan(false));
        openOnClick(R.id.rvofgvwbqdc, LuyenDocActivity.class); // Luyện đọc theo bài
        openOnClick(R.id.rmyi5bcbz0da, this::openListeningPractice); // Luyện nghe
        openOnClick(R.id.rdssehx7y1h, this::showGoalPicker); // Chỉnh mục tiêu phút/ngày
        openOnClick(R.id.r1cd68secamc, this::showReminderDialog); // Chuông nhắc học
        openOnClick(R.id.rh0afau1crl, this::openFeaturedReview); // Thẻ Đến lúc ôn tập
    }

    private void refreshDashboard() {
        bindHeader();
        bindStudyProgress();
        refreshDailyStep();
        bindFeaturedDeck();
    }

    private void refreshDailyStep() {
        int request = ++progressRequest;
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            GuestStudyProgress.Summary summary = GuestStudyProgress.summary(this);
            renderDailyStep(StudyStatsStore.goalMinutes(this),
                    summary.todaySeconds, summary.streakDays);
            return;
        }
        AuthApi.authenticated(this, "GET", "/api/study/summary", null, (status, body) -> {
            if (request != progressRequest || isFinishing() || isDestroyed()) return;
            if (status == 200) {
                renderDailyStep(body.optInt("goalMinutes", 15),
                        body.optInt("todaySeconds"), body.optInt("streakDays"));
            } else {
                TextView label = findViewById(R.id.rkgo7cb01ins);
                if (label != null) label.setText("Chưa tải được tiến độ hôm nay");
            }
        });
    }

    private void renderDailyStep(int goalMinutes, int todaySeconds, int streakDays) {
        int goal = Math.max(1, goalMinutes);
        int seconds = Math.max(0, todaySeconds);
        int percent = (int) Math.min(100L, (long) seconds * 100 / (goal * 60L));
        int minutes = seconds / 60;
        TextView streak = findViewById(R.id.rpyosh2z644p);
        TextView label = findViewById(R.id.rkgo7cb01ins);
        TextView percentage = findViewById(R.id.riltymx3ba6i);
        TextView hint = findViewById(R.id.rb7gjqkvwmi);
        if (streak != null) streak.setText(Math.max(0, streakDays) + " ngày");
        if (label != null) label.setText(minutes + " / " + goal + " phút hôm nay");
        if (percentage != null) percentage.setText(percent + "%");
        int remaining = Math.max(0, (goal * 60 - seconds + 59) / 60);
        if (hint != null) hint.setText(remaining == 0
                ? "Bạn đã hoàn thành mục tiêu hôm nay!"
                : "Thêm " + remaining + " phút nữa để hoàn thành mục tiêu!");
        View track = findViewById(R.id.rlweqjuxtkea);
        View fill = findViewById(R.id.r5hinrgcp8hg);
        if (track != null && fill != null) track.post(() -> {
            if (isFinishing() || isDestroyed()) return;
            ViewGroup.LayoutParams params = fill.getLayoutParams();
            params.width = track.getWidth() * percent / 100;
            fill.setLayoutParams(params);
        });
    }

    private void bindHeader() {
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        String greetingPrefix;
        if (hour < 12) {
            greetingPrefix = "Chào buổi sáng";
        } else if (hour < 18) {
            greetingPrefix = "Chào buổi chiều";
        } else {
            greetingPrefix = "Chào buổi tối";
        }

        String displayName = getSharedPreferences("auth", MODE_PRIVATE)
                .getString("display_name", "");
        String greeting = displayName.trim().isEmpty()
                ? greetingPrefix + " ☀"
                : greetingPrefix + ", " + displayName.trim();

        TextView greetingView = findViewById(R.id.rss8h8srlfcq);
        if (greetingView != null) greetingView.setText(greeting);

        TextView dateView = findViewById(R.id.rhpvnq9b04mk);
        if (dateView != null) dateView.setText(formatVietnameseDate(cal));
    }

    private void bindStudyProgress() {
        int streak = StudyStatsStore.currentStreakDays(this);
        int todayMin = StudyStatsStore.todayMinutes(this);
        int goalMin = StudyStatsStore.goalMinutes(this);
        int percent = Math.min(100, Math.round(todayMin * 100f / Math.max(1, goalMin)));

        TextView streakView = findViewById(R.id.rpyosh2z644p);
        if (streakView != null) {
            streakView.setText(streak > 0 ? streak + " ngày" : "Mục tiêu " + goalMin + "p");
        }

        TextView progressLabel = findViewById(R.id.rkgo7cb01ins);
        if (progressLabel != null) {
            progressLabel.setText(todayMin + " / " + goalMin + " phút hôm nay");
        }

        TextView percentView = findViewById(R.id.riltymx3ba6i);
        if (percentView != null) {
            percentView.setText(percent + "%");
        }

        TextView hintView = findViewById(R.id.rb7gjqkvwmi);
        if (hintView != null) {
            int remaining = Math.max(0, goalMin - todayMin);
            if (remaining == 0) {
                hintView.setText("Tuyệt vời! Bạn đã hoàn thành mục tiêu hôm nay.");
            } else {
                hintView.setText("Thêm " + remaining + " phút nữa để hoàn thành mục tiêu!");
            }
        }

        View track = findViewById(R.id.rlweqjuxtkea);
        View fill = findViewById(R.id.r5hinrgcp8hg);
        if (track != null && fill != null) {
            track.post(() -> {
                int trackWidth = track.getWidth();
                if (trackWidth <= 0) return;
                ViewGroup.LayoutParams params = fill.getLayoutParams();
                int targetWidth = percent == 0
                        ? Math.round(6 * getResources().getDisplayMetrics().density)
                        : Math.round(trackWidth * (percent / 100f));
                params.width = Math.max(0, Math.min(trackWidth, targetWidth));
                fill.setLayoutParams(params);
            });
        }
    }

    private void bindFeaturedDeck() {
        List<DeckStore.Deck> decks = SavedWords.decksWithCounts(this);
        featuredDeck = null;
        for (DeckStore.Deck deck : decks) {
            if (featuredDeck == null) {
                featuredDeck = deck;
            } else if (deck.due > featuredDeck.due
                    || (deck.due == featuredDeck.due && deck.total > featuredDeck.total)) {
                featuredDeck = deck;
            }
        }

        TextView nameView = findViewById(R.id.rxhqdho5n0sc);
        TextView statsView = findViewById(R.id.r5nyvjg8ogf);
        TextView ctaView = findViewById(R.id.r8f9abrhl2k);

        if (featuredDeck == null || featuredDeck.total == 0) {
            if (nameView != null) nameView.setText("Chưa có từ vựng để ôn");
            if (statsView != null) statsView.setText("Quét văn bản hoặc đồ vật để lưu từ đầu tiên");
            if (ctaView != null) ctaView.setText("Bắt đầu quét ảnh →");
            return;
        }

        if (nameView != null) nameView.setText(featuredDeck.name);
        if (statsView != null) {
            statsView.setText(featuredDeck.due + " từ cần ôn · " + featuredDeck.total + " từ đã lưu");
        }
        if (ctaView != null) {
            if (featuredDeck.due > 0) {
                ctaView.setText("Bắt đầu ôn " + featuredDeck.due + " từ →");
            } else {
                ctaView.setText("Đã ôn hết hôm nay · Luyện thêm " + featuredDeck.total + " từ →");
            }
        }
    }

    private void openFeaturedReview() {
        if (featuredDeck == null || featuredDeck.total == 0) {
            openScan(false);
            return;
        }
        Intent intent = new Intent(this, OnTheMatTu.class);
        intent.putExtra(OnTheMatTu.EXTRA_DECK_ID, featuredDeck.id);
        startActivity(intent);
    }

    private void openListeningPractice() {
        openScreen(LuyenNgheBaiActivity.class);
    }

    private void openScan(boolean objectMode) {
        Intent intent = new Intent(this, NhanDienVanBan.class);
        intent.putExtra(NhanDienVanBan.EXTRA_OBJECT_MODE, objectMode);
        startActivity(intent);
    }

    private void showGoalPicker() {
        int[] options = {5, 10, 15, 20, 30};
        String[] labels = {"5 phút / ngày", "10 phút / ngày", "15 phút / ngày",
                "20 phút / ngày", "30 phút / ngày"};
        int current = StudyStatsStore.goalMinutes(this);
        int checked = 2;
        for (int i = 0; i < options.length; i++) {
            if (options[i] == current) {
                checked = i;
                break;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Mục tiêu học mỗi ngày")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    StudyStatsStore.setGoalMinutes(this, options[which]);
                    dialog.dismiss();
                    bindStudyProgress();
                    if (!getSharedPreferences("auth", MODE_PRIVATE)
                            .getString("token", "").isEmpty()) {
                        JSONObject body = new JSONObject();
                        try { body.put("goalMinutes", options[which]); }
                        catch (Exception ignored) { }
                        AuthApi.authenticated(this, "PATCH", "/api/study/goal", body,
                                (status, result) -> refreshDailyStep());
                    } else {
                        refreshDailyStep();
                    }
                    Toast.makeText(this, "Đã đặt mục tiêu " + options[which] + " phút/ngày",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showReminderDialog() {
        boolean enabled = StudyStatsStore.reminderEnabled(this);
        int hour = StudyStatsStore.reminderHour(this);
        int minute = StudyStatsStore.reminderMinute(this);
        if (!enabled) {
            chooseReminderTime();
            return;
        }
        String current = String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute);
        AppDialog.select(this, "Nhắc học hằng ngày", new String[]{
                "Đổi giờ nhắc (hiện khoảng " + current + ")", "Tắt nhắc học"
        }, choice -> {
            if (choice == 0) chooseReminderTime();
            else {
                StudyStatsStore.setReminder(this, false, hour, minute);
                StudyReminderScheduler.cancel(this);
                AppNotice.show(this, "Đã tắt nhắc học hằng ngày");
            }
        });
    }

    private void chooseReminderTime() {
        AppDialog.time(this, "Chọn giờ nhắc học",
                StudyStatsStore.reminderHour(this), StudyStatsStore.reminderMinute(this),
                (hour, minute) -> {
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                        pendingReminderHour = hour;
                        pendingReminderMinute = minute;
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                    } else saveReminder(hour, minute);
                });
    }

    private void saveReminder(int hour, int minute) {
        StudyStatsStore.setReminder(this, true, hour, minute);
        StudyReminderScheduler.schedule(this);
        AppNotice.show(this, String.format(java.util.Locale.getDefault(),
                "Đã bật nhắc học khoảng %02d:%02d mỗi ngày", hour, minute));
    }

    private static String formatVietnameseDate(Calendar cal) {
        String[] days = {"Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
        String dow = days[cal.get(Calendar.DAY_OF_WEEK) - 1];
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH) + 1;
        return dow + ", " + day + " tháng " + month;
    }

    private void openOnClick(int viewId, Class<?> target) {
        openOnClick(viewId, () -> openScreen(target));
    }

    private void openOnClick(int viewId, Runnable action) {
        View view = findViewById(viewId);
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }

    private void openScreen(Class<?> target) {
        startActivity(new Intent(this, target));
    }
}
