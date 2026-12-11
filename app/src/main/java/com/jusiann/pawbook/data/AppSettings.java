package com.jusiann.pawbook.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class AppSettings {
    public static final int[] WARN_DAYS_OPTIONS = {3, 5, 7, 14};
    public static final int[] THEME_OPTIONS = {
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES};

    private static final String PREFS_NAME = "pawbook_settings";
    private static final String KEY_WARN_DAYS = "warn_days";
    private static final String KEY_NOTIFICATIONS = "notifications";
    private static final String KEY_THEME = "theme";
    private static final String KEY_WIDGET_PET = "widget_pet_";
    private static final int DEFAULT_WARN_DAYS = 7;

    private final SharedPreferences prefs;

    public AppSettings(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getWarnDays() {
        return prefs.getInt(KEY_WARN_DAYS, DEFAULT_WARN_DAYS);
    }

    public void setWarnDays(int days) {
        prefs.edit().putInt(KEY_WARN_DAYS, days).apply();
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply();
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public long getWidgetPetId(int widgetId) {
        return prefs.getLong(KEY_WIDGET_PET + widgetId, 0);
    }

    public void setWidgetPetId(int widgetId, long petId) {
        prefs.edit().putLong(KEY_WIDGET_PET + widgetId, petId).apply();
    }

    public void removeWidget(int widgetId) {
        prefs.edit().remove(KEY_WIDGET_PET + widgetId).apply();
    }
}
