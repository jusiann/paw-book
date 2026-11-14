package com.jusiann.pawbook.util;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Uygulama dili (Türkçe / İngilizce).
 * Seçim AppCompat ile uygulamaya özel kaydedilir; Android 13+ sistem ayarlarındaki dil seçimiyle de uyumludur.
 */
public final class Language {

    public static final String TURKISH = "tr";
    public static final String ENGLISH = "en";

    // Ekran yeniden oluşturulurken dilin değişip değişmediğini anlamak için kayıt anahtarı
    public static final String STATE_KEY = "language";

    private Language() {
    }

    /** Geçerli dil. Seçim yapılmadıysa cihaz diline bakılır, İngilizce dışındaki her dilde Türkçe kullanılır. */
    public static String current() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        Locale locale = locales.isEmpty() ? Locale.getDefault() : locales.get(0);
        return locale != null && ENGLISH.equals(locale.getLanguage()) ? ENGLISH : TURKISH;
    }

    // DİL DEĞİŞTİRME
    /** Türkçe ise İngilizceye, İngilizce ise Türkçeye geçer. Açık ekranlar yeni dilde yeniden oluşturulur. */
    public static void toggle() {
        String next = ENGLISH.equals(current()) ? TURKISH : ENGLISH;
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next));
    }
}
