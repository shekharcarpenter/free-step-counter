package org.secuso.privacyfriendlyactivitytracker.receivers;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;

import org.secuso.privacyfriendlyactivitytracker.R;
import org.secuso.privacyfriendlyactivitytracker.activities.MainActivity;
import org.secuso.privacyfriendlyactivitytracker.persistence.StepCountPersistenceHelper;
import org.secuso.privacyfriendlyactivitytracker.utils.WaterIntakeHelper;
import org.secuso.privacyfriendlyactivitytracker.utils.WaterReminderScheduler;

import java.util.Calendar;

/**
 * Fires a different type of hydration notification every 10 minutes between 10:00 AM and 8:00 PM.
 * Automatically stops after 8:00 PM and reschedules for 10:00 AM next day.
 */
public class WaterReminderReceiver extends BroadcastReceiver {

    public static final String WATER_CHANNEL_ID = "water_reminders";
    public static final String EXTRA_OPEN_WATER_PAGE = "open_water_page";
    private static final int BASE_NOTIFICATION_ID = 1001;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!WaterIntakeHelper.isWaterReminderEnabled(context)) {
            WaterReminderScheduler.cancelReminders(context);
            return;
        }

        Calendar now = Calendar.getInstance();
        if (WaterReminderScheduler.isWithinActiveWindow(now)) {
            showNextHydrationNotification(context);
        }

        // Schedule next 10-min reminder (or tomorrow 10:00 AM if >= 8:00 PM)
        WaterReminderScheduler.scheduleNextReminder(context);
    }

    public static void showNextHydrationNotification(Context context) {
        ensureNotificationChannel(context);

        int goalOz = WaterIntakeHelper.getGoalOz(context);
        int consumedOz = WaterIntakeHelper.getConsumedOz(context);
        int pct = Math.min(100, Math.round((consumedOz * 100f) / Math.max(1, goalOz)));
        int remainingOz = Math.max(0, goalOz - consumedOz);
        int todaySteps = StepCountPersistenceHelper.getStepCountForDay(Calendar.getInstance(), context);

        String[][] types = new String[][]{
                {context.getString(R.string.water_notif_title_1), context.getString(R.string.water_notif_body_1, pct, goalOz)},
                {context.getString(R.string.water_notif_title_2), context.getString(R.string.water_notif_body_2)},
                {context.getString(R.string.water_notif_title_3), remainingOz > 0
                        ? context.getString(R.string.water_notif_body_3_rem, remainingOz)
                        : context.getString(R.string.water_notif_body_3_done)},
                {context.getString(R.string.water_notif_title_4), context.getString(R.string.water_notif_body_4, todaySteps)},
                {context.getString(R.string.water_notif_title_5), context.getString(R.string.water_notif_body_5)},
                {context.getString(R.string.water_notif_title_6), context.getString(R.string.water_notif_body_6)},
                {context.getString(R.string.water_notif_title_7), context.getString(R.string.water_notif_body_7)},
                {context.getString(R.string.water_notif_title_8), context.getString(R.string.water_notif_body_8, consumedOz)},
                {context.getString(R.string.water_notif_title_9), context.getString(R.string.water_notif_body_9)},
                {context.getString(R.string.water_notif_title_10), context.getString(R.string.water_notif_body_10)}
        };

        int idx = WaterIntakeHelper.getNextNotificationIndex(context, types.length);
        String title = types[idx][0];
        String body = types[idx][1];

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra(EXTRA_OPEN_WATER_PAGE, true);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                BASE_NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context.getApplicationContext(), WATER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_water_drop_white)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setSound(Settings.System.DEFAULT_NOTIFICATION_URI)
                .setContentIntent(pendingIntent);

        NotificationManager nm = (NotificationManager) context.getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(BASE_NOTIFICATION_ID, builder.build());
        }
    }

    private static void ensureNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(WATER_CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(
                        WATER_CHANNEL_ID,
                        context.getString(R.string.water_notif_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                );
                channel.setDescription(context.getString(R.string.water_notif_channel_desc));
                nm.createNotificationChannel(channel);
            }
        }
    }
}
