package com.jusiann.pawbook.notification;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Task;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Language;
import com.jusiann.pawbook.view.auth.SplashActivity;

import java.time.LocalDateTime;

public class NotificationReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "reminders";

    private static final String ACTION_EVENT = "com.jusiann.pawbook.REMIND_EVENT";
    private static final String ACTION_TASK = "com.jusiann.pawbook.REMIND_TASK";
    private static final String ACTION_EVENT_SOON = "com.jusiann.pawbook.REMIND_EVENT_SOON";
    private static final String ACTION_TASK_SOON = "com.jusiann.pawbook.REMIND_TASK_SOON";
    private static final String ACTION_DAILY = "com.jusiann.pawbook.DAILY";
    private static final String EXTRA_DAILY = "daily";
    private static final String EXTRA_ID = "id";
    private static final String EXTRA_DUE = "due";

    private static final int NOTIFICATION_TASK_OFFSET = 1_000_000;
    private static final int NOTIFICATION_DAILY_OFFSET = 2_000_000;

    static Intent forEvent(Context context, long eventId, boolean due) {
        return new Intent(context, NotificationReceiver.class).setAction(ACTION_EVENT)
                .putExtra(EXTRA_ID, eventId).putExtra(EXTRA_DUE, due);
    }

    static Intent forTask(Context context, long taskId) {
        return new Intent(context, NotificationReceiver.class).setAction(ACTION_TASK).putExtra(EXTRA_ID, taskId);
    }

    static Intent forEventSoon(Context context, long eventId) {
        return new Intent(context, NotificationReceiver.class).setAction(ACTION_EVENT_SOON).putExtra(EXTRA_ID, eventId);
    }

    static Intent forTaskSoon(Context context, long taskId) {
        return new Intent(context, NotificationReceiver.class).setAction(ACTION_TASK_SOON).putExtra(EXTRA_ID, taskId);
    }

    static Intent forDaily(Context context, DailyNotification daily) {
        return new Intent(context, NotificationReceiver.class).setAction(ACTION_DAILY).putExtra(EXTRA_DAILY, daily.name());
    }

    @Override
    public void onReceive(Context base, Intent intent) {
        Context context = Language.wrap(base);
        String action = intent.getAction();
        if (action == null)
            return;
        long id = intent.getLongExtra(EXTRA_ID, 0);
        LocalDatabase database = LocalDatabase.getInstance(context);
        switch (action) {
            case ACTION_EVENT:
            case ACTION_EVENT_SOON:
                showEvent(context, database, id, action, intent.getBooleanExtra(EXTRA_DUE, false));
                break;
            case ACTION_TASK:
            case ACTION_TASK_SOON:
                showTask(context, database, id, ACTION_TASK_SOON.equals(action));
                break;
            case ACTION_DAILY:
                showDaily(context, database, intent.getStringExtra(EXTRA_DAILY));
                break;
            default:
                break;
        }
    }

    private static void showEvent(Context context, LocalDatabase database, long id, String action, boolean due) {
        Event event = database.getEvent(id);
        if (event == null || event.isDone())
            return;
        Pet pet = database.getPet(event.getPetId());
        LocalDateTime time = Dates.toLocal(event.getDateTime());
        String text;
        if (ACTION_EVENT_SOON.equals(action))
            text = context.getString(R.string.notify_event_soon, event.getTitle(),
                    Dates.formatTime(time.getHour(), time.getMinute()));
        else if (due)
            text = context.getString(R.string.notify_event_due, Dates.formatDateTime(context, event.getDateTime()));
        else
            text = Dates.formatCountdown(context, event);
        show(context, (int) id, title(pet, event.getTitle()), text);
    }

    private static void showTask(Context context, LocalDatabase database, long id, boolean soon) {
        Task task = database.getTask(id);
        if (task == null || !task.isActive())
            return;
        new NotificationScheduler(context).syncTask(task);
        if (task.isDoneToday())
            return;
        String title = task.getTitle(context);
        String text = soon
                ? context.getString(R.string.notify_task_soon, title, task.getTimeText())
                : context.getString(R.string.notify_task);
        show(context, NOTIFICATION_TASK_OFFSET + (int) id, title, text);
    }

    private static void showDaily(Context context, LocalDatabase database, String name) {
        DailyNotification daily;
        try {
            daily = DailyNotification.valueOf(name);
        } catch (IllegalArgumentException | NullPointerException e) {
            return;
        }
        new NotificationScheduler(context).syncDailyNotification(daily);
        DailyNotification.Message message = daily.build(context, database);
        if (message != null)
            show(context, NOTIFICATION_DAILY_OFFSET + daily.ordinal(), message.title, message.text);
    }

    private static String title(Pet pet, String title) {
        return pet == null ? title : pet.getName() + " · " + title;
    }

    // NOTIFICATION
    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.notify_channel), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.notify_channel_description));
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    public static boolean hasPermission(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private static void show(Context context, int notificationId, String title, String text) {
        if (!hasPermission(context))
            return;
        createChannel(context);
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, SplashActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }
}
