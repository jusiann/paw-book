package com.jusiann.pawbook;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.jusiann.pawbook.data.AppSettings;

public class PawBookApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(new AppSettings(this).getThemeMode());
    }
}
