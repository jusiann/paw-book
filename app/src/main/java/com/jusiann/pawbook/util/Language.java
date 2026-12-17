package com.jusiann.pawbook.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

public final class Language {
    private static final String TURKISH = "tr";
    private static final String ENGLISH = "en";

    private Language() {
    }

    public static String current() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        Locale locale = locales.isEmpty() ? Locale.getDefault() : locales.get(0);
        return locale != null && ENGLISH.equals(locale.getLanguage()) ? ENGLISH : TURKISH;
    }

    // LANGUAGE SWITCH
    public static void toggle() {
        String next = ENGLISH.equals(current()) ? TURKISH : ENGLISH;
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next));
    }

    @SuppressLint("AppBundleLocaleChanges")
    public static Context wrap(Context context) {
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.setLocale(Locale.forLanguageTag(current()));
        return context.createConfigurationContext(configuration);
    }
}
