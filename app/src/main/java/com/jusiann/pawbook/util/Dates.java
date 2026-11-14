package com.jusiann.pawbook.util;

import android.content.Context;

import com.jusiann.pawbook.R;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

/**
 * Tarih yardımcıları. Tarihler veritabanında yyyy-MM-dd olarak tutulur, ekranda uygulamanın diline göre yazılır.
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
}
