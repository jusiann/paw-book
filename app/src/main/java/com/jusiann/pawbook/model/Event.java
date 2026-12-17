package com.jusiann.pawbook.model;

import com.jusiann.pawbook.util.Dates;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Event {
    public final long id;
    public static final Comparator<Event> PENDING_FIRST = Comparator.comparing((Event event) -> event.done)
            .thenComparingLong(event -> event.done ? -event.dateTime : event.dateTime);

    public static List<Event> withStatus(List<Event> events, boolean done) {
        List<Event> result = new ArrayList<>();
        for (Event event : events)
            if (event.done == done)
                result.add(event);
        result.sort(PENDING_FIRST);
        return result;
    }

    private static final int MIN_PROGRESS = 4;

    public final long petId;
    public final EventType type;
    public final String title;
    public final long dateTime;
    public final String note;
    public final boolean done;
    public final RepeatType repeatType;
    public final long createdAt;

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
        return new Event(id, petId, type, title, dateTime, note, true, repeatType, createdAt);
    }

    public Event nextRepeat() {
        return new Event(0, petId, type, title, repeatType.next(dateTime), note, false, repeatType, 0);
    }
}
