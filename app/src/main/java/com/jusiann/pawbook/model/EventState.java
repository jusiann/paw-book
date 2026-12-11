package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

public enum EventState {
    DUE(R.color.status_bad),
    SOON(R.color.status_warn),
    UPCOMING(R.color.accent),
    DONE(R.color.ink_hint);

    private final int colorRes;

    EventState(int colorRes) {
        this.colorRes = colorRes;
    }

    public int getColorRes() {
        return colorRes;
    }

    public static EventState of(boolean done, long daysUntil, int warnDays) {
        if (done)
            return DONE;
        if (daysUntil <= 0)
            return DUE;
        if (daysUntil <= warnDays)
            return SOON;
        return UPCOMING;
    }

    public static EventState moreUrgent(EventState a, EventState b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }
}
