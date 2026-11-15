package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Olayın tekrarı. Tekrarlı bir olay tamamlanınca bir sonraki tarihe yenisi oluşturulur.
 */
public enum RepeatType {

    NONE(R.string.repeat_none),
    DAILY(R.string.repeat_daily),
    WEEKLY(R.string.repeat_weekly),
    MONTHLY(R.string.repeat_monthly);

    private final int labelRes;

    RepeatType(int labelRes) {
        this.labelRes = labelRes;
    }

    public int getLabelRes() {
        return labelRes;
    }

    /** Verilen zamandan bir sonraki tekrarın zamanı (milisaniye). NONE için aynı değer döner. */
    public long next(long millis) {
        ZonedDateTime time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
        switch (this) {
            case DAILY:
                return time.plusDays(1).toInstant().toEpochMilli();
            case WEEKLY:
                return time.plusWeeks(1).toInstant().toEpochMilli();
            case MONTHLY:
                return time.plusMonths(1).toInstant().toEpochMilli();
            default:
                return millis;
        }
    }

    public static RepeatType fromCode(String code) {
        try {
            return valueOf(code);
        } catch (IllegalArgumentException | NullPointerException e) {
            return NONE;
        }
    }
}
