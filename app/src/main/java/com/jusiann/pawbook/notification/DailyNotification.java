package com.jusiann.pawbook.notification;

import android.content.Context;
import android.content.SharedPreferences;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Task;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

enum DailyNotification {
    MORNING(8, 30) {
        @Override
        Message build(Context context, LocalDatabase database) {
            List<Task> tasks = activeTasks(database);
            if (tasks.isEmpty())
                return null;

            return new Message(context.getString(R.string.daily_morning_title),
                    context.getResources().getQuantityString(R.plurals.daily_morning_text, tasks.size(),
                            tasks.size(), titles(context, tasks)));
        }
    },

    MEMORY(13, 0) {
        @Override
        Message build(Context context, LocalDatabase database) {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            LocalDate today = LocalDate.now();
            String lastSuggestion = prefs.getString(KEY_LAST_MEMORY_SUGGESTION, null);
            if (lastSuggestion != null && LocalDate.parse(lastSuggestion).plusDays(MEMORY_SUGGESTION_GAP_DAYS).isAfter(today))
                return null;

            Pet chosen = null;
            long chosenDays = -1;
            for (Pet pet : database.getPets()) {
                List<Memory> memories = database.getMemories(pet.getId());
                long days = memories.isEmpty() ? Long.MAX_VALUE
                        : ChronoUnit.DAYS.between(LocalDate.parse(memories.get(0).getDate()), today);
                if (days >= MEMORY_AFTER_DAYS && days > chosenDays) {
                    chosen = pet;
                    chosenDays = days;
                }
            }
            if (chosen == null)
                return null;

            prefs.edit().putString(KEY_LAST_MEMORY_SUGGESTION, today.toString()).apply();
            String text = chosenDays == Long.MAX_VALUE
                    ? context.getString(R.string.daily_memory_first)
                    : context.getResources().getQuantityString(R.plurals.daily_memory_text,
                    (int) chosenDays, (int) chosenDays);
            return new Message(context.getString(R.string.daily_memory_title, chosen.getName()), text);
        }
    },

    EVENING(20, 30) {
        @Override
        Message build(Context context, LocalDatabase database) {
            List<Task> tasks = activeTasks(database);
            if (tasks.isEmpty())
                return null;
            List<Task> left = new ArrayList<>();
            for (Task task : tasks)
                if (!task.isDoneToday())
                    left.add(task);
            if (left.isEmpty())

                return new Message(context.getString(R.string.daily_evening_done_title),
                        context.getString(R.string.daily_evening_done_text));
            return new Message(
                    context.getResources().getQuantityString(R.plurals.daily_evening_left_title, left.size(), left.size()),
                    context.getString(R.string.daily_evening_left_text, titles(context, left)));
        }
    };

    private static final String PREFS_NAME = "pawbook_daily";
    private static final String KEY_LAST_MEMORY_SUGGESTION = "last_memory_suggestion";
    private static final int MEMORY_AFTER_DAYS = 7;
    private static final int MEMORY_SUGGESTION_GAP_DAYS = 3;

    final int hour;
    final int minute;

    DailyNotification(int hour, int minute) {
        this.hour = hour;
        this.minute = minute;
    }

    abstract Message build(Context context, LocalDatabase database);

    private static List<Task> activeTasks(LocalDatabase database) {
        List<Task> active = new ArrayList<>();
        for (Task task : database.getTasks(LocalDate.now().toString()))
            if (task.isActive())
                active.add(task);
        return active;
    }

    private static String titles(Context context, List<Task> tasks) {
        List<String> titles = new ArrayList<>();
        for (Task task : tasks)
            titles.add(task.getTitle(context));
        return String.join(", ", titles);
    }

    static final class Message {
        final String title;
        final String text;

        Message(String title, String text) {
            this.title = title;
            this.text = text;
        }
    }
}
