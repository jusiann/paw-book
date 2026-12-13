package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public enum RepeatType implements Labeled {
    NONE(R.string.repeat_none),
    DAILY(R.string.repeat_daily),
    WEEKLY(R.string.repeat_weekly),
    MONTHLY(R.string.repeat_monthly);

    private final int labelRes;

    RepeatType(int labelRes) {
        this.labelRes = labelRes;
    }

    @Override
    public int getLabelRes() {
        return labelRes;
    }

    public long next(long millis) {
        ZonedDateTime time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
        switch (this) {
            case DAILY:
                return time.plusDays(1).toInstant().toEpochMilli();
            case WEEKLY:
                return time.plusWeeks(1).toInstant().toEpochMilli();
            case MONTHLY:
                // shortcut: ay sonu kayar (31 Ocak -> 28 Şubat -> 28 Mart), ilk gün saklanmıyor; düzeltmek için events'e sütun gerekir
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
