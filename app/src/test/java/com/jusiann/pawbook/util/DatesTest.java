package com.jusiann.pawbook.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class DatesTest {
    @Test
    public void millisRoundTrip() {
        long millis = Dates.toMillis("2027-03-05", 9, 30);
        assertEquals(LocalDateTime.of(2027, 3, 5, 9, 30), Dates.toLocal(millis));
    }

    @Test
    public void daysUntilCountsCalendarDays() {
        String tomorrow = LocalDate.now().plusDays(1).toString();
        assertEquals(1, Dates.daysUntil(Dates.toMillis(tomorrow, 0, 1)));
        String today = LocalDate.now().toString();
        assertEquals(0, Dates.daysUntil(Dates.toMillis(today, 23, 59)));
    }

    @Test
    public void formatsTimeAndIsoDate() {
        assertEquals("09:05", Dates.formatTime(9, 5));
        assertEquals("2027-01-05", Dates.toIso(2027, 1, 5));
    }
}
