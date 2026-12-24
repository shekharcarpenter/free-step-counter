package org.secuso.privacyfriendlyactivitytracker.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import org.secuso.privacyfriendlyactivitytracker.receivers.WaterReminderReceiver;

import java.util.Calendar;

/**
 * Schedules Drink Water reminders every 10 minutes between 10:00 AM and 8:00 PM.
 * Outside that window (after 8:00 PM / before 10:00 AM), notifications stop and resume at 10:00 AM.
 */
public class WaterReminderScheduler {

    private static final String LOG_TAG = WaterReminderScheduler.class.getName();
    private static final int REQUEST_CODE = 4210;

    public static boolean isWithinActiveWindow(Calendar now) {
        int minutesOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int startMin = WaterIntakeHelper.START_HOUR * 60; // 10:00 AM
        int endMin = WaterIntakeHelper.END_HOUR * 60;     // 8:00 PM
        return minutesOfDay >= startMin && minutesOfDay <= endMin;
    }

    public static void scheduleIfEnabled(Context context) {
        if (WaterIntakeHelper.isWaterReminderEnabled(context)) {
            scheduleNextReminder(context);
        } else {
            cancelReminders(context);
        }
    }

    public static void scheduleNextReminder(Context context) {
        if (!WaterIntakeHelper.isWaterReminderEnabled(context)) {
            cancelReminders(context);
            return;
        }

        Calendar next = computeNextTriggerTime(Calendar.getInstance());
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        PendingIntent pendingIntent = buildPendingIntent(context);
        long triggerAtMillis = next.getTimeInMillis();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } catch (SecurityException e) {
                Log.w(LOG_TAG, "Exact alarm not permitted, falling back to inexact allowWhileIdle: " + e.getMessage());
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            try {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } catch (SecurityException e) {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } else {
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }

        Log.i(LOG_TAG, "Scheduled next water reminder at: " + next.getTime());
    }

    public static Calendar computeNextTriggerTime(Calendar now) {
        Calendar next = (Calendar) now.clone();
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);

        int minutesOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int startMin = WaterIntakeHelper.START_HOUR * 60;
        int endMin = WaterIntakeHelper.END_HOUR * 60;

        if (minutesOfDay < startMin) {
            // Before 10:00 AM -> schedule today at 10:00 AM
            next.set(Calendar.HOUR_OF_DAY, WaterIntakeHelper.START_HOUR);
            next.set(Calendar.MINUTE, 0);
            return next;
        }

        if (minutesOfDay >= endMin) {
            // At or after 8:00 PM -> stop for tonight, resume tomorrow at 10:00 AM
            next.add(Calendar.DAY_OF_MONTH, 1);
            next.set(Calendar.HOUR_OF_DAY, WaterIntakeHelper.START_HOUR);
            next.set(Calendar.MINUTE, 0);
            return next;
        }

        // Within 10:00 AM .. 7:59 PM -> schedule +10 minutes
        next.add(Calendar.MINUTE, WaterIntakeHelper.INTERVAL_MINUTES);
        int nextMinutes = next.get(Calendar.HOUR_OF_DAY) * 60 + next.get(Calendar.MINUTE);
        if (nextMinutes > endMin || next.get(Calendar.DAY_OF_YEAR) != now.get(Calendar.DAY_OF_YEAR)) {
            next = (Calendar) now.clone();
            next.add(Calendar.DAY_OF_MONTH, 1);
            next.set(Calendar.HOUR_OF_DAY, WaterIntakeHelper.START_HOUR);
            next.set(Calendar.MINUTE, 0);
            next.set(Calendar.SECOND, 0);
            next.set(Calendar.MILLISECOND, 0);
        }
        return next;
    }

    public static void cancelReminders(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(buildPendingIntent(context));
        }
    }

    private static PendingIntent buildPendingIntent(Context context) {
        Intent intent = new Intent(context, WaterReminderReceiver.class);
        return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
