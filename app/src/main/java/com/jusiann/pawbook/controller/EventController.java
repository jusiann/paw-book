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
            if (isGuest()) {
                runOnMain(onSynced);
                return;
            }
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

    // SAVE AND UPDATE
    public void saveEvent(Event event, Runnable onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (post(event, onError) != null)
                    runOnMain(onSaved);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    public void updateEvent(Event event, Runnable onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (patch(event, onError) != null)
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
                Event current = database.getEvent(event.id);
                if (current == null || current.done)
                    return;
                if (event.isRepeating() && post(event.nextRepeat(), onError) == null)
                    return;
                if (patch(event.markDone(), onError) == null)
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
                if (!isGuest() && send("DELETE", SupabaseClient.EVENTS + "?id=eq." + id, null, onError) == null)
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

    private Event post(Event event, IntConsumer onError) throws IOException, JSONException {
        if (isGuest())
            return store(new Event(newLocalId(), event.petId, event.type, event.title, event.dateTime, event.note,
                    event.done, event.repeatType, System.currentTimeMillis()), true);
        Response response = send("POST", SupabaseClient.EVENTS, toJson(event).toString(), onError);
        return response == null ? null : store(fromJson(new JSONArray(response.body).getJSONObject(0)), true);
    }

    private Event patch(Event event, IntConsumer onError) throws IOException, JSONException {
        if (isGuest()) {
            // Formdan gelen olayda oluşturma zamanı yok, kayıttakini koru
            Event stored = database.getEvent(event.id);
            long createdAt = stored != null ? stored.createdAt : System.currentTimeMillis();
            return store(new Event(event.id, event.petId, event.type, event.title, event.dateTime, event.note,
                    event.done, event.repeatType, createdAt), false);
        }
        Response response = send("PATCH", SupabaseClient.EVENTS + "?id=eq." + event.id, toJson(event).toString(), onError);
        return response == null ? null : store(fromJson(new JSONArray(response.body).getJSONObject(0)), false);
    }

    // Kaydedilen olay (Supabase'ten dönen ya da misafirin) yerele yazılır
    private Event store(Event saved, boolean isNew) {
        if (isNew)
            database.saveEvent(saved);
        else
            database.updateEvent(saved);
        refreshWidgets();
        reminders.syncEvent(saved);
        return saved;
    }

    // JSON
    private static JSONObject toJson(Event event) throws JSONException {
        return new JSONObject()
                .put("pet_id", event.petId)
                .put("type", event.type.name())
                .put("title", event.title)
                .put("date_time", Instant.ofEpochMilli(event.dateTime).toString())
                .put("note", event.note.isEmpty() ? JSONObject.NULL : event.note)
                .put("done", event.done)
                .put("repeat_type", event.repeatType.name());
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
