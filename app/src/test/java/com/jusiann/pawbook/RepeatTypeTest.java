package com.jusiann.pawbook;

import static org.junit.Assert.assertEquals;

import com.jusiann.pawbook.model.RepeatType;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

public class RepeatTypeTest {
    private static long at(int year, int month, int day) {
        return LocalDateTime.of(year, month, day, 10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    @Test
    public void nextMovesByOneStep() {
        assertEquals(at(2027, 1, 16), RepeatType.DAILY.next(at(2027, 1, 15)));
        assertEquals(at(2027, 1, 22), RepeatType.WEEKLY.next(at(2027, 1, 15)));
        assertEquals(at(2027, 2, 15), RepeatType.MONTHLY.next(at(2027, 1, 15)));
        assertEquals(at(2027, 1, 15), RepeatType.NONE.next(at(2027, 1, 15)));
    }

    @Test
    public void monthlyClampsToEndOfShortMonth() {
        assertEquals(at(2027, 2, 28), RepeatType.MONTHLY.next(at(2027, 1, 31)));
    }
}
