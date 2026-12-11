package com.jusiann.pawbook.model;

import android.content.Context;

import com.jusiann.pawbook.util.Dates;

public class Task extends Record {
    private final DailyTask kind;
    private final boolean active;
    private final int hour;
    private final int minute;
    private final boolean doneToday;

    public Task(long id, DailyTask kind, boolean active, int hour, int minute, boolean doneToday) {
        super(id);
        this.kind = kind;
        this.active = active;
        this.hour = hour;
        this.minute = minute;
        this.doneToday = doneToday;
    }

    public DailyTask getKind() {
        return kind;
    }

    public String getTitle(Context context) {
        return context.getString(kind.getTitleRes());
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isDoneToday() {
        return doneToday;
    }

    public String getTimeText() {
        return Dates.formatTime(hour, minute);
    }

    @Override
    public String toString() {
        return super.toString() + " " + kind;
    }
}
