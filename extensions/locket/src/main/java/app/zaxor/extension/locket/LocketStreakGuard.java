// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketStreakGuard.java
// Java / Android API 26+ / Offline Streak Analyzer & Local Non-Root Streak Guard Notification Reminder

package app.zaxor.extension.locket;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Computes active Locket posting streaks offline from indexed moments and delivers non-root
 * local evening notifications via {@link NotificationManager} when today's streak is still open.
 */
@SuppressWarnings("unused")
public final class LocketStreakGuard {

    private static final String CHANNEL_ID = "zaxor_streak_guard_v1";
    private static final int NOTIFICATION_ID = 0x5A5354; // "ZST"
    private static final String PREF_LAST_NOTIFIED_DAY = "lp_streak_guard_last_day";

    public static final class StreakStatus {
        public final boolean postedToday;
        public final int currentStreakDays;
        public final int todayMomentsCount;

        public StreakStatus(boolean postedToday, int currentStreakDays, int todayMomentsCount) {
            this.postedToday = postedToday;
            this.currentStreakDays = currentStreakDays;
            this.todayMomentsCount = todayMomentsCount;
        }
    }

    private LocketStreakGuard() {
    }

    /** Computes current streak & today's activity purely offline from indexed moments. */
    public static StreakStatus computeStreakStatus(List<LocketBulkSaveManager.MomentItem> moments,
                                                   LocalDate today, ZoneId zone) {
        if (moments == null || moments.isEmpty() || today == null) {
            return new StreakStatus(false, 0, 0);
        }
        ZoneId z = zone != null ? zone : ZoneId.systemDefault();
        Set<LocalDate> activeDays = new HashSet<>();
        int todayCount = 0;
        for (LocketBulkSaveManager.MomentItem m : moments) {
            if (m == null || m.timestampMs <= 0L) {
                continue;
            }
            LocalDate d = Instant.ofEpochMilli(m.timestampMs).atZone(z).toLocalDate();
            activeDays.add(d);
            if (d.equals(today)) {
                todayCount++;
            }
        }
        boolean postedToday = todayCount > 0;
        int streak = 0;
        LocalDate cursor = postedToday ? today : today.minusDays(1);
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return new StreakStatus(postedToday, streak, todayCount);
    }

    /** Called on app foreground; fires once per evening if Streak Guard is enabled and today has no moment yet. */
    public static void checkAndNotifyIfDue(Context context) {
        if (context == null || LocketPatchesSettings.isPaused()) {
            return;
        }
        if (!LocketPatchesSettings.isApplied(LocketPatchFeature.MEMORIES_CALENDAR_FAVORITES)
                || !LocketPatchesSettings.isActive(LocketPatchFeature.MEMORIES_CALENDAR_FAVORITES)
                || !LocketPatchesSettings.getOptionBoolean(LocketPatchOption.STREAK_GUARD_ENABLED)) {
            return;
        }
        int targetHour = LocketPatchesSettings.getOptionInt(LocketPatchOption.STREAK_GUARD_HOUR);
        LocalTime nowTime = LocalTime.now();
        if (nowTime.getHour() < targetHour) {
            return;
        }
        LocalDate today = LocalDate.now();
        String todayKey = today.toString();
        if (todayKey.equals(LocketPatchesSettings.getExtraString(PREF_LAST_NOTIFIED_DAY, ""))) {
            return;
        }
        List<LocketBulkSaveManager.MomentItem> moments = LocketBulkSaveManager.getIndexedMomentsSnapshot();
        if (moments.isEmpty()) {
            return;
        }
        StreakStatus status = computeStreakStatus(moments, today, ZoneId.systemDefault());
        if (!status.postedToday) {
            if (postReminderNotification(context, status.currentStreakDays, false)) {
                LocketPatchesSettings.setExtraString(context, PREF_LAST_NOTIFIED_DAY, todayKey);
            }
        }
    }

    /** Fires a real local notification immediately so the user can verify Streak Guard works on their phone. */
    public static boolean sendTestReminderNow(Context context, int currentStreakDays) {
        return postReminderNotification(context, currentStreakDays, true);
    }

    private static boolean postReminderNotification(Context context, int streakDays, boolean isTest) {
        if (context == null) {
            return false;
        }
        try {
            if (Build.VERSION.SDK_INT >= 33
                    && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != PackageManager.PERMISSION_GRANTED) {
                LocketPatchesLogger.warn("StreakGuard", "POST_NOTIFICATIONS permission not granted");
                return false;
            }
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        LocketI18n.tr("Nhắc giữ chuỗi lửa Locket", "Locket Streak Guard"),
                        NotificationManager.IMPORTANCE_HIGH
                );
                ch.setDescription(LocketI18n.tr(
                        "Thông báo cục bộ nhắc đăng Locket trước khi đứt chuỗi ngày",
                        "Local reminder before midnight to keep your Locket streak alive"
                ));
                nm.createNotificationChannel(ch);
            }

            Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            PendingIntent pi = null;
            if (launch != null) {
                int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
                pi = PendingIntent.getActivity(context, NOTIFICATION_ID, launch, piFlags);
            }

            String title = isTest
                    ? LocketI18n.tr("🔥 Kiểm tra Nhắc Giữ Chuỗi Locket", "🔥 Locket Streak Guard Test")
                    : LocketI18n.tr("🔥 Sắp hết ngày! Đừng để đứt chuỗi Locket", "🔥 Don't break your Locket streak!");
            String body = streakDays > 0
                    ? LocketI18n.tr(
                            "Bạn đang giữ chuỗi " + streakDays + " ngày liên tiếp — bấm chụp 1 tấm ngay trước 00:00!",
                            "Your " + streakDays + "-day streak is waiting — snap a quick moment before midnight!")
                    : LocketI18n.tr(
                            "Hôm nay bạn chưa chụp Locket nào — mở camera bắt đầu chuỗi mới ngay!",
                            "You haven't posted a Locket today — open camera to start a new streak!");

            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, CHANNEL_ID)
                    : new Notification.Builder(context);
            b.setSmallIcon(context.getApplicationInfo().icon)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setAutoCancel(true);
            if (pi != null) {
                b.setContentIntent(pi);
            }
            nm.notify(NOTIFICATION_ID, b.build());
            LocketPatchesLogger.info("StreakGuard", "Posted local streak reminder (test=" + isTest + ", streak=" + streakDays + ")");
            return true;
        } catch (Throwable t) {
            LocketPatchesLogger.warn("StreakGuard", "Notification failed: " + t.getMessage());
            return false;
        }
    }
}
