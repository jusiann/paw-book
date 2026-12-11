package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

public enum DailyTask {
    FOOD(R.string.task_food, R.drawable.ic_task_food, 8, 0, true),
    WATER(R.string.task_water, R.drawable.ic_task_water, 9, 0, true),
    WALK(R.string.task_walk, R.drawable.ic_task_walk, 17, 0, true),
    GROOM(R.string.task_groom, R.drawable.ic_task_groom, 19, 0, false),
    PLAY(R.string.task_play, R.drawable.ic_task_play, 20, 0, false);

    private final int titleRes;
    private final int iconRes;
    private final int hour;
    private final int minute;
    private final boolean activeByDefault;

    DailyTask(int titleRes, int iconRes, int hour, int minute, boolean activeByDefault) {
        this.titleRes = titleRes;
        this.iconRes = iconRes;
        this.hour = hour;
        this.minute = minute;
        this.activeByDefault = activeByDefault;
    }

    public int getTitleRes() {
        return titleRes;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public boolean isActiveByDefault() {
        return activeByDefault;
    }

    public long getId() {
        return ordinal() + 1;
    }

    public static DailyTask fromId(long id) {
        DailyTask[] all = values();
        return id >= 1 && id <= all.length ? all[(int) id - 1] : null;
    }
}
