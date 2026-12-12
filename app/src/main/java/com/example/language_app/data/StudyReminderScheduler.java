package com.example.language_app.data;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.example.language_app.HomeActivity;
import com.example.language_app.R;

import java.util.Calendar;

/** Hẹn một lần nhắc theo giờ người dùng chọn; sau khi nhận sẽ hẹn ngày kế tiếp. */
public final class StudyReminderScheduler {
    private static final String ACTION_REMIND = "com.example.language_app.STUDY_REMINDER";
    private static final String CHANNEL = "daily_study_reminder";
    private static final int REQUEST = 1201;
    private static final int NOTIFICATION = 1201;

    private StudyReminderScheduler() { }

    public static void schedule(Context context) {
        if (!StudyStatsStore.reminderEnabled(context)) return;
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, StudyStatsStore.reminderHour(context));
        next.set(Calendar.MINUTE, StudyStatsStore.reminderMinute(context));
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis())
            next.add(Calendar.DAY_OF_YEAR, 1);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                next.getTimeInMillis(), reminderIntent(context));
    }

    public static void cancel(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.cancel(reminderIntent(context));
    }

    private static PendingIntent reminderIntent(Context context) {
        Intent intent = new Intent(context, StudyReminderReceiver.class).setAction(ACTION_REMIND);
        return PendingIntent.getBroadcast(context, REQUEST, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static final class StudyReminderReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || !ACTION_REMIND.equals(intent.getAction())
                    || !StudyStatsStore.reminderEnabled(context)) return;
            showNotification(context);
            schedule(context);
        }
    }

    public static final class StudyReminderBootReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_TIME_CHANGED.equals(action)
                    || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
                schedule(context);
            }
        }
    }

    private static void showNotification(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,
                "Nhắc học hằng ngày", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(context, REQUEST,
                new Intent(context, HomeActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_bookmark_check)
                .setContentTitle("Đến giờ học rồi!")
                .setContentText("Dành vài phút ôn từ và luyện đọc hôm nay nhé.")
                .setAutoCancel(true)
                .setContentIntent(open)
                .build();
        manager.notify(NOTIFICATION, notification);
    }
}
