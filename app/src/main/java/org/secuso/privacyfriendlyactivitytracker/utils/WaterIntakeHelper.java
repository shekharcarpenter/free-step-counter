package org.secuso.privacyfriendlyactivitytracker.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Persists daily water intake (resets automatically at midnight) and water reminder settings.
 */
public class WaterIntakeHelper {

    public static final String PREF_WATER_GOAL_OZ = "org.secuso.privacyfriendlyactivitytracker.pref.water_goal_oz";
    public static final String PREF_WATER_CONSUMED_OZ = "org.secuso.privacyfriendlyactivitytracker.pref.water_consumed_oz";
    public static final String PREF_WATER_DATE = "org.secuso.privacyfriendlyactivitytracker.pref.water_date";
    public static final String PREF_WATER_NOTIF_ENABLED = "org.secuso.privacyfriendlyactivitytracker.pref.water_notif_enabled";
    public static final String PREF_WATER_LAST_NOTIF_INDEX = "org.secuso.privacyfriendlyactivitytracker.pref.water_last_notif_index";

    public static final int DEFAULT_GOAL_OZ = 50;
    public static final int START_HOUR = 10; // 10:00 AM
    public static final int END_HOUR = 20;   // 8:00 PM
    public static final int INTERVAL_MINUTES = 10;

    private static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static void ensureToday(SharedPreferences prefs) {
        String today = todayKey();
        String saved = prefs.getString(PREF_WATER_DATE, "");
        if (!today.equals(saved)) {
            prefs.edit()
                    .putString(PREF_WATER_DATE, today)
                    .putInt(PREF_WATER_CONSUMED_OZ, 0)
                    .apply();
        }
    }

    public static int getGoalOz(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return Math.max(10, prefs.getInt(PREF_WATER_GOAL_OZ, DEFAULT_GOAL_OZ));
    }

    public static void setGoalOz(Context context, int goalOz) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().putInt(PREF_WATER_GOAL_OZ, Math.max(10, goalOz)).apply();
    }

    public static int getConsumedOz(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        ensureToday(prefs);
        return Math.max(0, prefs.getInt(PREF_WATER_CONSUMED_OZ, 0));
    }

    public static int addWaterOz(Context context, int deltaOz) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        ensureToday(prefs);
        int updated = Math.max(0, prefs.getInt(PREF_WATER_CONSUMED_OZ, 0) + deltaOz);
        prefs.edit().putInt(PREF_WATER_CONSUMED_OZ, updated).apply();
        return updated;
    }

    public static boolean isWaterReminderEnabled(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(PREF_WATER_NOTIF_ENABLED, true);
    }

    public static void setWaterReminderEnabled(Context context, boolean enabled) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().putBoolean(PREF_WATER_NOTIF_ENABLED, enabled).apply();
    }

    public static int getNextNotificationIndex(Context context, int totalTypes) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        int last = prefs.getInt(PREF_WATER_LAST_NOTIF_INDEX, -1);
        int next = (last + 1) % Math.max(1, totalTypes);
        prefs.edit().putInt(PREF_WATER_LAST_NOTIF_INDEX, next).apply();
        return next;
    }
}
