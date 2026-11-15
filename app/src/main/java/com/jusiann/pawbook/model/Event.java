package com.jusiann.pawbook.model;

/**
 * Bir hayvana ait bakım olayı (aşı, kontrol, ilaç...). id Supabase'den gelir; henüz kaydedilmemiş olayda 0'dır.
 * Zamanlar milisaniye (epoch) olarak tutulur, ekranda cihazın saat dilimine göre yazılır.
 */
public class Event {

    private final long id;
    private final long petId;
    private final EventType type;
    private final String title;
    private final long dateTime;
    private final String note;
    private final boolean done;
    private final RepeatType repeatType;
    // Olayın eklendiği an: geri sayım çubuğu buradan olay zamanına doğru dolar
    private final long createdAt;

    public Event(long id, long petId, EventType type, String title, long dateTime, String note, boolean done,
                 RepeatType repeatType, long createdAt) {
        this.id = id;
        this.petId = petId;
        this.type = type;
        this.title = title;
        this.dateTime = dateTime;
        this.note = note;
        this.done = done;
        this.repeatType = repeatType;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public long getPetId() {
        return petId;
    }

    public EventType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public long getDateTime() {
        return dateTime;
    }

    public String getNote() {
        return note;
    }

    public boolean isDone() {
        return done;
    }

    public RepeatType getRepeatType() {
        return repeatType;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
