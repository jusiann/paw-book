package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.model.Task;
import com.jusiann.pawbook.notification.NotificationScheduler;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class TaskController extends BaseController {
    private static final int STREAK_LIMIT_DAYS = 365;

    private final LocalDatabase database;
    private final NotificationScheduler reminders;

    public TaskController(Context context) {
        database = LocalDatabase.getInstance(context);
        reminders = new NotificationScheduler(context);
    }

    // LOADING
    public void loadToday(Consumer<List<Task>> onTasks, IntConsumer onStreak) {
        runInBackground(() -> {
            List<Task> tasks = database.getTasks(today());
            int streak = streak(database.countTasksOn(today()));

            runOnMain(() -> {
                onTasks.accept(tasks);
                onStreak.accept(streak);
            });
        });
    }

    // TIME
    public void setTime(Task task, int hour, int minute, Runnable onChanged) {
        runInBackground(() -> {
            database.setTaskTime(task.getId(), hour, minute);
            reminders.syncTask(database.getTask(task.getId()));
            runOnMain(onChanged);
        });
    }

    // ACTIVATION
    public void setActive(Task task, boolean active, Runnable onChanged) {
        runInBackground(() -> {
            database.setTaskActive(task.getId(), active);
            reminders.syncTask(database.getTask(task.getId()));
            runOnMain(onChanged);
        });
    }

    // DONE
    public void setDoneToday(Task task, boolean done, Runnable onChanged) {
        runInBackground(() -> {
            database.setTaskDone(task.getId(), today(), done);
            runOnMain(onChanged);
        });
    }

    // STREAK
    private int streak(int taskCount) {
        if (taskCount == 0)
            return 0;
        LocalDate day = LocalDate.now();
        if (!isDayComplete(day))
            day = day.minusDays(1);
        int streak = 0;
        while (streak < STREAK_LIMIT_DAYS && isDayComplete(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    private boolean isDayComplete(LocalDate day) {
        int required = database.countTasksOn(day.toString());
        return required > 0 && database.countTasksDone(day.toString()) >= required;
    }

    private static String today() {
        return LocalDate.now().toString();
    }
}
