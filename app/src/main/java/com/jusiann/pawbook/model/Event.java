package com.jusiann.pawbook.model;

import com.jusiann.pawbook.util.Dates;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Event extends Record {
    public static final Comparator<Event> PENDING_FIRST = Comparator.comparing(Event::isDone)
            .thenComparingLong(event -> event.isDone() ? -event.getDateTime() : event.getDateTime());

    public static List<Event> withStatus(List<Event> events, boolean done) {
        List<Event> result = new ArrayList<>();
        for (Event event : events)
            if (event.isDone() == done)
                result.add(event);
        result.sort(PENDING_FIRST);
        return result;
    }

    private static final int MIN_PROGRESS = 4;

    private final long petId;
    private final EventType type;
    private final String title;
    private final long dateTime;
    private final String note;
    private final boolean done;
    private final RepeatType repeatType;
    private final long createdAt;

    public Event(long id, long petId, EventType type, String title, long dateTime, String note, boolean done,
                 RepeatType repeatType, long createdAt) {
        super(id);
        this.petId = petId;
        this.type = type;
        this.title = title;
        this.dateTime = dateTime;
        this.note = note;
        this.done = done;
        this.repeatType = repeatType;
        this.createdAt = createdAt;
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

    // STATE
    public long getDaysUntil() {
        return Dates.daysUntil(dateTime);
    }

    public EventState getState(int warnDays) {
        return EventState.of(done, getDaysUntil(), warnDays);
    }

    public int getProgress() {
        long total = dateTime - createdAt;
        long passed = System.currentTimeMillis() - createdAt;
        if (getDaysUntil() <= 0 || total <= 0 || passed >= total)
            return 100;
        return (int) Math.max(MIN_PROGRESS, passed * 100 / total);
    }

    // COMPLETION AND REPEAT
    public boolean isRepeating() {
        return repeatType != RepeatType.NONE;
    }

    public Event markDone() {
        return new Event(getId(), petId, type, title, dateTime, note, true, repeatType, createdAt);
    }

    public Event nextRepeat() {
        return new Event(0, petId, type, title, repeatType.next(dateTime), note, false, repeatType, 0);
    }

    @Override
    public String toString() {
        return super.toString() + " " + title;
    }
}
