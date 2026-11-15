package com.jusiann.pawbook.controller;

import android.content.Context;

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

/**
 * Olay işlemleri. Hayvanlarda olduğu gibi yazma önce Supabase'e gider, sonra yerel kopya güncellenir;
 * listeler yerel kopyadan okunur.
 */
public class EventController extends DataController {

    public EventController(Context context) {
        super(context);
    }

    // LİSTELEME
    /**
     * Tüm olaylar, zamana göre sıralı. onLoaded iki kez çağrılabilir: önce yerel kopyayla, sonra güncel listeyle.
     * Sunucuya ulaşılamazsa onError çağrılır, ekranda yerel liste kalır.
     */
    public void loadEvents(Consumer<List<Event>> onLoaded, IntConsumer onError) {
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
                runOnMain(() -> onLoaded.accept(events));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    /** Tek olayı yerel kopyadan okur. Bulunamazsa onLoaded'a null gelir. */
    public void getEvent(long id, Consumer<Event> onLoaded) {
        runInBackground(() -> {
            Event event = database.getEvent(id);
            runOnMain(() -> onLoaded.accept(event));
        });
    }

    // KAYDETME
    /** id'si 0 olan olay eklenir, diğerleri güncellenir. */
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

    // TAMAMLAMA
    /**
     * Olayı yapıldı olarak işaretler. Tekrarlı olayda bir sonraki tarihe aynı olaydan yenisi eklenir.
     */
    public void completeEvent(Event event, Runnable onCompleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                Event done = new Event(event.getId(), event.getPetId(), event.getType(), event.getTitle(),
                        event.getDateTime(), event.getNote(), true, event.getRepeatType(), event.getCreatedAt());
                if (save(done, onError) == null)
                    return;
                if (event.getRepeatType() != RepeatType.NONE) {
                    Event next = new Event(0, event.getPetId(), event.getType(), event.getTitle(),
                            event.getRepeatType().next(event.getDateTime()), event.getNote(), false,
                            event.getRepeatType(), 0);
                    if (save(next, onError) == null)
                        return;
                }
                runOnMain(onCompleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // SİLME
    public void deleteEvent(long id, Runnable onDeleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (send("DELETE", SupabaseClient.EVENTS + "?id=eq." + id, null, onError) == null)
                    return;
                database.deleteEvent(id);
                runOnMain(onDeleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    /** Olayı sunucuya ve yerel kopyaya yazar. Başarısızsa onError çağrılmıştır ve null döner. */
    private Event save(Event event, IntConsumer onError) throws IOException, JSONException {
        Response response = event.getId() == 0
                ? send("POST", SupabaseClient.EVENTS, toJson(event).toString(), onError)
                : send("PATCH", SupabaseClient.EVENTS + "?id=eq." + event.getId(), toJson(event).toString(), onError);
        if (response == null)
            return null;
        Event saved = fromJson(new JSONArray(response.body).getJSONObject(0));
        database.saveEvent(saved);
        return saved;
    }

    // JSON DÖNÜŞÜMLERİ
    private static JSONObject toJson(Event event) throws JSONException {
        // user_id ve created_at gönderilmez, Supabase kendisi doldurur. Zaman UTC olarak yazılır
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

    /** Supabase zamanı "2026-11-20T10:00:00+00:00" biçiminde döndürür. */
    private static long toMillis(String timestamp) {
        return OffsetDateTime.parse(timestamp).toInstant().toEpochMilli();
    }
}
