package com.jusiann.pawbook.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Task;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class NotificationScheduler {
    private static final String TAG = "NotificationScheduler";
    private static final long WINDOW_MS = 10 * 60 * 1000;
    private static final int WARN_HOUR = 9;
    private static final long SOON_MS = 60 * 60 * 1000;
    private static final int CODE_WARN = 0;
    private static final int CODE_DUE = 1;
    private static final int CODE_TASK = 2;
    private static final int CODE_KINDS = 3;

    private final Context context;
    private final AlarmManager alarmManager;
    private final LocalDatabase database;
    private final AppSettings settings;

    public NotificationScheduler(Context context) {
        this.context = context.getApplicationContext();
        alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        database = LocalDatabase.getInstance(context);
        settings = new AppSettings(context);
    }

    // BULK
    public void syncAll() {
        for (Event event : database.getEvents())
            syncEvent(event);
        for (Task task : database.getTasks(LocalDate.now().toString()))
            syncTask(task);
        syncDailyNotifications();
    }

    public void cancelAll() {
        for (Event event : database.getEvents())
            cancelEvent(event.id);
        for (Task task : database.getTasks(LocalDate.now().toString()))
            cancelTask(task.id);
        cancelDailyNotifications();
    }

    // EVENTS
    public void syncEvent(Event event) {
        cancelEvent(event.id);
        if (event.done || !settings.isNotificationsEnabled())
            return;
        LocalDate eventDay = toLocal(event.dateTime).toLocalDate();
        long warnAt = toMillis(eventDay.minusDays(settings.getWarnDays()).atTime(WARN_HOUR, 0));
        schedule(warnAt, code(event.id, CODE_WARN), NotificationReceiver.forEvent(context, event.id, false));
        schedule(event.dateTime, code(event.id, CODE_DUE), NotificationReceiver.forEvent(context, event.id, true));
        schedule(event.dateTime - SOON_MS, code(event.id, CODE_DUE), NotificationReceiver.forEventSoon(context, event.id));
    }

    public void cancelEvent(long eventId) {
        cancel(code(eventId, CODE_WARN), NotificationReceiver.forEvent(context, eventId, false));
        cancel(code(eventId, CODE_DUE), NotificationReceiver.forEvent(context, eventId, true));
        cancel(code(eventId, CODE_DUE), NotificationReceiver.forEventSoon(context, eventId));
    }

    // TASKS
    public void syncTask(Task task) {
        cancelTask(task.id);
        if (!task.active || !settings.isNotificationsEnabled())
            return;
        LocalDateTime due = nextOccurrence(task.hour, task.minute);
        schedule(toMillis(due), code(task.id, CODE_TASK), NotificationReceiver.forTask(context, task.id));
        LocalDateTime soon = due.minusNanos(SOON_MS * 1_000_000);
        if (!soon.isAfter(LocalDateTime.now()))
            soon = soon.plusDays(1);
        schedule(toMillis(soon), code(task.id, CODE_TASK), NotificationReceiver.forTaskSoon(context, task.id));
    }

    public void cancelTask(long taskId) {
        cancel(code(taskId, CODE_TASK), NotificationReceiver.forTask(context, taskId));
        cancel(code(taskId, CODE_TASK), NotificationReceiver.forTaskSoon(context, taskId));
    }

    public void syncDailyNotifications() {
        for (DailyNotification daily : DailyNotification.values())
            syncDailyNotification(daily);
    }

    void syncDailyNotification(DailyNotification daily) {
        cancelDailyNotification(daily);
        if (settings.isNotificationsEnabled())

            schedule(toMillis(nextOccurrence(daily.hour, daily.minute)), daily.ordinal(),
                    NotificationReceiver.forDaily(context, daily));
    }

    public void cancelDailyNotifications() {
        for (DailyNotification daily : DailyNotification.values())
            cancelDailyNotification(daily);
    }

    private void cancelDailyNotification(DailyNotification daily) {
        cancel(daily.ordinal(), NotificationReceiver.forDaily(context, daily));
    }

    private static LocalDateTime nextOccurrence(int hour, int minute) {
        LocalDateTime next = LocalDate.now().atTime(hour, minute);
        return next.isAfter(LocalDateTime.now()) ? next : next.plusDays(1);
    }

    // ALARM
    private void schedule(long triggerAt, int requestCode, Intent intent) {
        if (triggerAt <= System.currentTimeMillis())
            return;
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, WINDOW_MS, pendingIntent(requestCode, intent));
        Log.d(TAG, "Alarm " + intent.getAction() + " #" + requestCode + " at " + Instant.ofEpochMilli(triggerAt));
    }

    private void cancel(int requestCode, Intent intent) {
        alarmManager.cancel(pendingIntent(requestCode, intent));
    }

    private PendingIntent pendingIntent(int requestCode, Intent intent) {
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static int code(long id, int kind) {
        return (int) (id * CODE_KINDS + kind);
    }

    private static LocalDateTime toLocal(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private static long toMillis(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
