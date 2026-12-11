package com.example.language_app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.example.language_app.screens.LichSuTraCuu;
import com.example.language_app.screens.NhanDienVanBan;
import com.example.language_app.screens.ThuVienBoThe;
import com.example.language_app.data.GuestStudyProgress;

public class HomeActivity extends AppCompatActivity {
    private static final int DEFAULT_GOAL_MINUTES = 15;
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
        progressHandler.removeCallbacks(progressRefresh);
        refreshDailyStep();
        progressHandler.postDelayed(progressRefresh, 30000);
    }

    @Override
    protected void onPause() {
        progressHandler.removeCallbacks(progressRefresh);
        progressRequest++;
        super.onPause();
    }

    private void refreshDailyStep() {
        int request = ++progressRequest;
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            int goal = getSharedPreferences("profile_settings", MODE_PRIVATE)
                    .getInt("guest_goal_minutes", DEFAULT_GOAL_MINUTES);
            GuestStudyProgress.Summary summary = GuestStudyProgress.summary(this);
            renderDailyStep(goal, summary.todaySeconds, summary.streakDays);
            return;
        }
        AuthApi.authenticated(this, "GET", "/api/study/summary", null, (status, body) -> {
            if (request != progressRequest || isFinishing() || isDestroyed()) return;
            if (status == 200) {
                renderDailyStep(body.optInt("goalMinutes", DEFAULT_GOAL_MINUTES),
                        body.optInt("todaySeconds"), body.optInt("streakDays"));
            } else {
                ((TextView) findViewById(R.id.rpyosh2z644p)).setText("—");
                ((TextView) findViewById(R.id.rkgo7cb01ins))
                        .setText("Chưa tải được tiến độ hôm nay");
                ((TextView) findViewById(R.id.riltymx3ba6i)).setText("—");
                ((TextView) findViewById(R.id.rb7gjqkvwmi))
                        .setText("Kiểm tra kết nối rồi mở lại trang chủ.");
                setDailyStepProgress(0);
            }
        });
    }

    private void renderDailyStep(int goalMinutes, int todaySeconds, int streakDays) {
        int goal = Math.max(1, goalMinutes);
        int seconds = Math.max(0, todaySeconds);
        int percent = (int) Math.min(100L, (long) seconds * 100 / ((long) goal * 60));
        int minutes = seconds / 60;
        ((TextView) findViewById(R.id.rpyosh2z644p))
                .setText(Math.max(0, streakDays) + " ngày");
        ((TextView) findViewById(R.id.rkgo7cb01ins))
                .setText(minutes + " / " + goal + " phút hôm nay");
        ((TextView) findViewById(R.id.riltymx3ba6i)).setText(percent + "%");
        int remaining = Math.max(0, (goal * 60 - seconds + 59) / 60);
        ((TextView) findViewById(R.id.rb7gjqkvwmi))
                .setText(remaining == 0 ? "Bạn đã hoàn thành mục tiêu hôm nay!"
                        : "Thêm " + remaining + " phút nữa để hoàn thành mục tiêu!");
        setDailyStepProgress(percent);
    }

    private void setDailyStepProgress(int percent) {
        View track = findViewById(R.id.rlweqjuxtkea);
        View fill = findViewById(R.id.r5hinrgcp8hg);
        track.post(() -> {
            if (isFinishing() || isDestroyed()) return;
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) fill.getLayoutParams();
            params.width = track.getWidth() * percent / 100;
            fill.setLayoutParams(params);
        });
    }

    /**
     * Gắn sự kiện cho thanh điều hướng dưới và các thẻ chức năng chính.
     * Dùng chung một helper để tránh lặp code và tránh NullPointerException.
     */
    private void bindNavigation() {
        // Thanh điều hướng dưới.
        openOnClick(R.id.rt3469uxsr2, ThuVienBoThe.class);   // Thẻ từ
        openOnClick(R.id.rt585stvgec, NhanDienVanBan.class);  // Quét ảnh
        openOnClick(R.id.recwu6dhemii, LichSuTraCuu.class);  // Lịch sử

        // Thẻ chức năng trên trang chủ.
        openOnClick(R.id.rws2ga7cbm7, ThuVienBoThe.class);   // Xem bộ thẻ
        openOnClick(R.id.r9rd5lh7xvyr, NhanDienVanBan.class); // Quét ảnh

        // Cá nhân: dùng được không cần tài khoản.
        openOnClick(R.id.rxuil1b4j7nn, ProfileActivity.class);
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
