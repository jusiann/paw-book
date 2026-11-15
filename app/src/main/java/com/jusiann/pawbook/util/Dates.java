package com.jusiann.pawbook.util;

import android.content.Context;

import com.jusiann.pawbook.R;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Tarih yardımcıları. Doğum tarihi yyyy-MM-dd, olay zamanı milisaniye olarak tutulur; ekranda uygulamanın diline
 * ve cihazın saat dilimine göre yazılır.
 */
public final class Dates {

    private Dates() {
    }

    public static String toIso(int year, int month, int day) {
        return LocalDate.of(year, month, day).toString();
    }

    public static boolean isFuture(String isoDate) {
        return LocalDate.parse(isoDate).isAfter(LocalDate.now());
    }

    /** Örnek: "12 Haz 2023" ya da "Jun 12, 2023". */
    public static String format(Context context, String isoDate) {
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        return LocalDate.parse(isoDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale));
    }

    /** Doğum tarihinden yaş: bir yaşından küçükse ay olarak yazılır. */
    public static String formatAge(Context context, String birthDate) {
        Period age = Period.between(LocalDate.parse(birthDate), LocalDate.now());
        if (age.getYears() >= 1)
            return context.getString(R.string.age_years, age.getYears());
        return context.getString(R.string.age_months, Math.max(age.getMonths(), 0));
    }

    // OLAY ZAMANI (milisaniye)
    /** Seçilen tarih ve saati milisaniyeye çevirir. */
    public static long toMillis(String isoDate, int hour, int minute) {
        return LocalDate.parse(isoDate).atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static LocalDateTime toLocal(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    /** Bugünden olay gününe kalan gün sayısı: bugün 0, yarın 1, dün -1. */
    public static long daysUntil(long millis) {
        return ChronoUnit.DAYS.between(LocalDate.now(), toLocal(millis).toLocalDate());
    }

    /** Örnek: "20 Kas 2026, 10:00". */
    public static String formatDateTime(Context context, long millis) {
        LocalDateTime time = toLocal(millis);
        return format(context, time.toLocalDate().toString()) + ", " + formatTime(time.getHour(), time.getMinute());
    }

    public static String formatTime(int hour, int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }
}
