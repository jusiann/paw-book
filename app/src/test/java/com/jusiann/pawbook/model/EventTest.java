package com.jusiann.pawbook.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public class EventTest {
    private static final int WARN_DAYS = 3;

    private static long inDays(int days) {
        return LocalDate.now().plusDays(days).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static Event event(long id, long dateTime, boolean done, RepeatType repeat) {
        return new Event(id, 1, EventType.VACCINE, "Kuduz", dateTime, "", done, repeat, inDays(-10));
    }

    // STATE
    @Test
    public void stateFollowsDaysLeft() {
        assertEquals(EventState.DUE, event(1, inDays(-2), false, RepeatType.NONE).getState(WARN_DAYS));
        assertEquals(EventState.DUE, event(1, inDays(0), false, RepeatType.NONE).getState(WARN_DAYS));
        assertEquals(EventState.SOON, event(1, inDays(WARN_DAYS), false, RepeatType.NONE).getState(WARN_DAYS));
        assertEquals(EventState.UPCOMING, event(1, inDays(WARN_DAYS + 1), false, RepeatType.NONE).getState(WARN_DAYS));
        assertEquals(EventState.DONE, event(1, inDays(-2), true, RepeatType.NONE).getState(WARN_DAYS));
    }

    @Test
    public void moreUrgentPicksTheWorseState() {
        assertEquals(EventState.DUE, EventState.moreUrgent(EventState.SOON, EventState.DUE));
        assertEquals(EventState.SOON, EventState.moreUrgent(EventState.SOON, EventState.UPCOMING));
    }

    @Test
    public void progressIsFullWhenDue() {
        assertEquals(100, event(1, inDays(0), false, RepeatType.NONE).getProgress());
        int progress = event(1, inDays(10), false, RepeatType.NONE).getProgress();
        assertTrue(progress >= 4 && progress < 100);
    }

    // COMPLETION AND REPEAT
    @Test
    public void markDoneKeepsTheSameEvent() {
        Event done = event(7, inDays(1), false, RepeatType.NONE).markDone();
        assertEquals(7, done.id);
        assertTrue(done.done);
    }

    // Yeni tekrar sunucuda yeni kayıt olur, bu yüzden id 0
    @Test
    public void nextRepeatIsANewPendingEvent() {
        Event monthly = event(7, inDays(1), true, RepeatType.MONTHLY);
        Event next = monthly.nextRepeat();
        assertEquals(0, next.id);
        assertFalse(next.done);
        assertEquals(RepeatType.MONTHLY.next(monthly.dateTime), next.dateTime);
        assertTrue(monthly.isRepeating());
        assertFalse(event(1, inDays(1), false, RepeatType.NONE).isRepeating());
    }

    @Test
    public void withStatusSortsPendingSoonestFirstAndDoneNewestFirst() {
        Event late = event(1, inDays(5), false, RepeatType.NONE);
        Event soon = event(2, inDays(1), false, RepeatType.NONE);
        Event oldDone = event(3, inDays(-9), true, RepeatType.NONE);
        Event newDone = event(4, inDays(-1), true, RepeatType.NONE);
        List<Event> all = Arrays.asList(late, oldDone, soon, newDone);

        assertEquals(Arrays.asList(soon, late), Event.withStatus(all, false));
        assertEquals(Arrays.asList(newDone, oldDone), Event.withStatus(all, true));
    }
}
