package com.jusiann.pawbook.util;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Event;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class Dates {
    private Dates() {
    }

    public static String toIso(int year, int month, int day) {
        return LocalDate.of(year, month, day).toString();
    }

    public static boolean isFuture(String isoDate) {
        return LocalDate.parse(isoDate).isAfter(LocalDate.now());
    }

    public static String formatMonth(Context context, String isoDate) {
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        String month = LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale));
        return month.substring(0, 1).toUpperCase(locale) + month.substring(1);
    }

    public static String format(Context context, String isoDate) {
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        return LocalDate.parse(isoDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale));
    }

    public static String formatAge(Context context, String birthDate) {
        Period age = Period.between(LocalDate.parse(birthDate), LocalDate.now());
        if (age.getYears() >= 1)
            return context.getString(R.string.age_years, age.getYears());
        return context.getString(R.string.age_months, Math.max(age.getMonths(), 0));
    }

    public static long toMillis(String isoDate, int hour, int minute) {
        return LocalDate.parse(isoDate).atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static LocalDateTime toLocal(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    public static long daysUntil(long millis) {
        return ChronoUnit.DAYS.between(LocalDate.now(), toLocal(millis).toLocalDate());
    }

    public static String formatDateTime(Context context, long millis) {
        LocalDateTime time = toLocal(millis);
        return format(context, time.toLocalDate().toString()) + ", " + formatTime(time.getHour(), time.getMinute());
    }

    public static String formatTime(int hour, int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    public static String formatCountdown(Context context, Event event) {
        if (event.isDone())
            return context.getString(R.string.event_done);
        int days = (int) event.getDaysUntil();
        if (days == 0)
            return context.getString(R.string.event_today);
        if (days < 0)
            return context.getResources().getQuantityString(R.plurals.event_days_late, -days, -days);
        return context.getResources().getQuantityString(R.plurals.event_days_left, days, days);
    }

    public static String formatCountdownShort(Context context, Event event) {
        int days = (int) event.getDaysUntil();
        if (days == 0)
            return context.getString(R.string.event_today);
        if (days < 0)
            return context.getString(R.string.widget_late);
        return context.getResources().getQuantityString(R.plurals.days_count, days, days);
    }
}
