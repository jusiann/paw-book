package com.jusiann.pawbook.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.util.ArrayMap;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;

import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SessionStore;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventState;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Language;
import com.jusiann.pawbook.util.PetPhotos;
import com.jusiann.pawbook.view.main.MainActivity;
import com.jusiann.pawbook.view.pet.PetDetailActivity;
import com.jusiann.pawbook.view.pet.PetWidgetConfigActivity;
import com.jusiann.pawbook.view.auth.SplashActivity;

import java.util.Map;

public class PetWidgetProvider extends AppWidgetProvider {
    private static final int COMPACT_BELOW_HEIGHT_DP = 110;
    private static final int NARROW_BELOW_WIDTH_DP = 190;
    private static final int MIN_WIDTH_DP = 110;
    private static final int MIN_HEIGHT_DP = 40;
    private static final int AVATAR_NORMAL_DP = 40;
    private static final int AVATAR_COMPACT_DP = 34;
    private static final int AVATAR_NARROW_DP = 24;
    private static final int AVATAR_RADIUS_DP = 10;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        PendingResult result = goAsync();

        new Thread(() -> {
            try {
                for (int widgetId : widgetIds)
                    render(context, manager, widgetId);
            } finally {
                result.finish();
            }
        }).start();
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int widgetId, Bundle options) {
        PendingResult result = goAsync();

        new Thread(() -> {
            try {
                render(context, manager, widgetId);
            } finally {
                result.finish();
            }
        }).start();
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        AppSettings settings = new AppSettings(context);
        for (int widgetId : widgetIds)
            settings.removeWidget(widgetId);
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] widgetIds = manager.getAppWidgetIds(new ComponentName(context, PetWidgetProvider.class));
        for (int widgetId : widgetIds)
            render(context, manager, widgetId);
    }

    // RENDER
    public static void render(Context base, AppWidgetManager manager, int widgetId) {
        Context context = Language.wrap(base);
        WidgetData data = WidgetData.load(context, widgetId);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Map<SizeF, RemoteViews> variants = new ArrayMap<>();
            variants.put(new SizeF(MIN_WIDTH_DP, MIN_HEIGHT_DP),
                    build(context, widgetId, R.layout.widget_pet_compact_narrow, true, data));
            variants.put(new SizeF(NARROW_BELOW_WIDTH_DP, MIN_HEIGHT_DP),
                    build(context, widgetId, R.layout.widget_pet_compact, true, data));
            variants.put(new SizeF(MIN_WIDTH_DP, COMPACT_BELOW_HEIGHT_DP),
                    build(context, widgetId, R.layout.widget_pet, true, data));
            variants.put(new SizeF(NARROW_BELOW_WIDTH_DP, COMPACT_BELOW_HEIGHT_DP),
                    build(context, widgetId, R.layout.widget_pet, false, data));
            manager.updateAppWidget(widgetId, new RemoteViews(variants));
            return;
        }

        Bundle options = manager.getAppWidgetOptions(widgetId);
        int widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
        boolean narrow = widthDp > 0 && widthDp < NARROW_BELOW_WIDTH_DP;
        boolean compact = heightDp > 0 && heightDp < COMPACT_BELOW_HEIGHT_DP;
        int layout = !compact ? R.layout.widget_pet
                : narrow ? R.layout.widget_pet_compact_narrow : R.layout.widget_pet_compact;
        manager.updateAppWidget(widgetId, build(context, widgetId, layout, narrow || compact, data));
    }

    private static RemoteViews build(Context context, int widgetId, int layout, boolean shortCountdown, WidgetData data) {
        RemoteViews views = new RemoteViews(context.getPackageName(), layout);
        switch (data.state) {
            case SIGNED_OUT:
                showMessage(views, context.getString(R.string.widget_signed_out));
                views.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(context, widgetId,
                        new Intent(context, SplashActivity.class), PendingIntent.FLAG_IMMUTABLE));
                break;
            case PET_MISSING:
                showMessage(views, context.getString(R.string.widget_pet_missing));
                Intent configure = new Intent(context, PetWidgetConfigActivity.class)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
                views.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(context, widgetId,
                        configure, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
                break;
            default:
                showPet(context, views, data.pet, data.next, data.warnDays, shortCountdown, avatarDp(layout));
                PendingIntent open = TaskStackBuilder.create(context)
                        .addNextIntent(new Intent(context, MainActivity.class))
                        .addNextIntent(PetDetailActivity.newIntent(context, data.pet.getId()))
                        .getPendingIntent(widgetId, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                views.setOnClickPendingIntent(R.id.widgetRoot, open);
                break;
        }
        return views;
    }

    private static final class WidgetData {
        enum State {SIGNED_OUT, PET_MISSING, PET}

        final State state;
        final Pet pet;
        final Event next;
        final int warnDays;

        private WidgetData(State state, Pet pet, Event next, int warnDays) {
            this.state = state;
            this.pet = pet;
            this.next = next;
            this.warnDays = warnDays;
        }

        static WidgetData load(Context context, int widgetId) {
            AppSettings settings = new AppSettings(context);
            if (!new SessionStore(context).hasSession())
                return new WidgetData(State.SIGNED_OUT, null, null, settings.getWarnDays());
            LocalDatabase database = LocalDatabase.getInstance(context);
            Pet pet = database.getPet(settings.getWidgetPetId(widgetId));
            if (pet == null)
                return new WidgetData(State.PET_MISSING, null, null, settings.getWarnDays());
            return new WidgetData(State.PET, pet, nextEvent(database, pet.getId()), settings.getWarnDays());
        }
    }

    private static Event nextEvent(LocalDatabase database, long petId) {
        Event next = null;
        for (Event event : database.getEvents())
            if (event.getPetId() == petId && !event.isDone()
                    && (next == null || event.getDateTime() < next.getDateTime()))
                next = event;
        return next;
    }

    private static void showMessage(RemoteViews views, String message) {
        views.setViewVisibility(R.id.widgetContent, View.GONE);
        views.setViewVisibility(R.id.tvMessage, View.VISIBLE);
        views.setTextViewText(R.id.tvMessage, message);
    }

    private static int avatarDp(int layout) {
        return layout == R.layout.widget_pet ? AVATAR_NORMAL_DP
                : layout == R.layout.widget_pet_compact ? AVATAR_COMPACT_DP : AVATAR_NARROW_DP;
    }

    private static void showAvatar(Context context, RemoteViews views, Pet pet, int sizeDp) {
        float density = context.getResources().getDisplayMetrics().density;
        Bitmap photo = PetPhotos.roundedThumb(context, pet.getId(), Math.round(sizeDp * density),
                AVATAR_RADIUS_DP * density);
        if (photo != null) {
            views.setImageViewBitmap(R.id.ivSpecies, photo);
            views.setInt(R.id.ivSpecies, "setColorFilter", 0);
        } else {
            views.setImageViewResource(R.id.ivSpecies, pet.getSpecies().getIconRes());
            views.setInt(R.id.ivSpecies, "setColorFilter", ContextCompat.getColor(context, R.color.ink));
        }
    }

    private static void showPet(Context context, RemoteViews views, Pet pet, Event next, int warnDays,
                                boolean shortCountdown, int avatarDp) {
        views.setViewVisibility(R.id.tvMessage, View.GONE);
        views.setViewVisibility(R.id.widgetContent, View.VISIBLE);
        showAvatar(context, views, pet, avatarDp);
        views.setTextViewText(R.id.tvPetName, pet.getName());
        views.setTextViewText(R.id.tvPetInfo, context.getString(R.string.pet_summary,
                pet.getSpecies().getLabel(context), Dates.formatAge(context, pet.getBirthDate())));

        boolean hasEvent = next != null;
        views.setViewVisibility(R.id.eventRow, hasEvent ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.tvCountdown, hasEvent ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.tvNoEvent, hasEvent ? View.GONE : View.VISIBLE);
        views.setTextViewText(R.id.tvNoEvent, context.getString(R.string.widget_no_event));
        views.setViewVisibility(R.id.pbAccent, View.GONE);
        views.setViewVisibility(R.id.pbWarn, View.GONE);
        views.setViewVisibility(R.id.pbBad, View.GONE);
        if (!hasEvent)
            return;

        EventState state = next.getState(warnDays);
        int color = ContextCompat.getColor(context, state.getColorRes());
        views.setTextViewText(R.id.tvEventTitle, next.getTitle());
        views.setImageViewResource(R.id.ivEventType, next.getType().getIconRes());
        views.setInt(R.id.ivEventType, "setColorFilter", color);
        views.setTextViewText(R.id.tvCountdown,
                shortCountdown ? Dates.formatCountdownShort(context, next) : Dates.formatCountdown(context, next));
        views.setTextColor(R.id.tvCountdown, color);

        int bar = state == EventState.DUE ? R.id.pbBad : state == EventState.SOON ? R.id.pbWarn : R.id.pbAccent;
        views.setViewVisibility(bar, View.VISIBLE);
        views.setProgressBar(bar, 100, next.getProgress(), false);
    }
}
