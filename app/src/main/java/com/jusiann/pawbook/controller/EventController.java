package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventType;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.util.ErrorMessages;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class EventController extends DataController {
    public EventController(Context context) {
        super(context);
    }

    // LOADING
    public void loadEvents(Consumer<List<Event>> onLoaded, IntConsumer onError) {
        loadEvents(onLoaded, onError, () -> {
        });
    }

    public void loadEvents(Consumer<List<Event>> onLoaded, IntConsumer onError, Runnable onSynced) {
        runInBackground(() -> {
            List<Event> cached = database.getEvents();
            runOnMain(() -> onLoaded.accept(cached));
            try {
                Response response = send("GET", SupabaseClient.EVENTS + "?select=*&order=date_time.asc", null, onError);
                if (response == null)
                    return;
                JSONArray rows = new JSONArray(response.body);
                List<Event> events = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++)
                    events.add(fromJson(rows.getJSONObject(i)));
                database.replaceEvents(events);
                refreshWidgets();
                for (Event event : events)
                    reminders.syncEvent(event);
                runOnMain(() -> {
                    onLoaded.accept(events);
                    onSynced.run();
                });
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    public void getEvent(long id, Consumer<Event> onLoaded) {
        runInBackground(() -> {
            Event event = database.getEvent(id);
            runOnMain(() -> onLoaded.accept(event));
        });
    }

    // SAVE
    public void saveEvent(Event event, Runnable onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (save(event, onError) != null)
                    runOnMain(onSaved);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // COMPLETE
    public void completeEvent(Event event, IntConsumer onCompleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                Event current = database.getEvent(event.getId());
                if (current == null || current.isDone())
                    return;
                // Sonraki olay önce kaydedilir: ikinci istek düşerse tekrar zinciri kopmaz
                if (event.isRepeating() && save(event.nextRepeat(), onError) == null)
                    return;
                if (save(event.markDone(), onError) == null)
                    return;
                int messageRes = event.isRepeating() ? R.string.event_completed_repeat : R.string.event_completed;
                runOnMain(() -> onCompleted.accept(messageRes));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // DELETE
    public void deleteEvent(long id, Runnable onDeleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (send("DELETE", SupabaseClient.EVENTS + "?id=eq." + id, null, onError) == null)
                    return;
                database.deleteEvent(id);
                refreshWidgets();
                reminders.cancelEvent(id);
                runOnMain(onDeleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    private Event save(Event event, IntConsumer onError) throws IOException, JSONException {
        Response response = event.isNew()
                ? send("POST", SupabaseClient.EVENTS, toJson(event).toString(), onError)
                : send("PATCH", SupabaseClient.EVENTS + "?id=eq." + event.getId(), toJson(event).toString(), onError);
        if (response == null)
            return null;
        Event saved = fromJson(new JSONArray(response.body).getJSONObject(0));
        database.saveEvent(saved);
        refreshWidgets();
        reminders.syncEvent(saved);
        return saved;
    }

    // JSON
    private static JSONObject toJson(Event event) throws JSONException {
        return new JSONObject()
                .put("pet_id", event.getPetId())
                .put("type", event.getType().name())
                .put("title", event.getTitle())
                .put("date_time", Instant.ofEpochMilli(event.getDateTime()).toString())
                .put("note", event.getNote().isEmpty() ? JSONObject.NULL : event.getNote())
                .put("done", event.isDone())
                .put("repeat_type", event.getRepeatType().name());
    }

    private static Event fromJson(JSONObject json) throws JSONException {
        return new Event(
                json.getLong("id"),
                json.getLong("pet_id"),
                EventType.fromCode(json.getString("type")),
                json.getString("title"),

                toMillis(json.getString("date_time")),
                json.isNull("note") ? "" : json.getString("note"),
                json.getBoolean("done"),
                RepeatType.fromCode(json.getString("repeat_type")),
                toMillis(json.getString("created_at")));
    }

    private static long toMillis(String timestamp) {
        return OffsetDateTime.parse(timestamp).toInstant().toEpochMilli();
    }
}
