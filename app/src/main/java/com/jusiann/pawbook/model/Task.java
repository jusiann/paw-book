package com.jusiann.pawbook.model;

import android.content.Context;

import com.jusiann.pawbook.util.Dates;

public class Task {
    public final long id;
    public final DailyTask kind;
    public final boolean active;
    public final int hour;
    public final int minute;
    public final boolean doneToday;

    public Task(long id, DailyTask kind, boolean active, int hour, int minute, boolean doneToday) {
        this.id = id;
        this.kind = kind;
        this.active = active;
        this.hour = hour;
        this.minute = minute;
        this.doneToday = doneToday;
    }

    public String getTitle(Context context) {
        return context.getString(kind.titleRes);
    }

    public String getTimeText() {
        return Dates.formatTime(hour, minute);
    }
}
