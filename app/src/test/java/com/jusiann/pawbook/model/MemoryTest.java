package com.jusiann.pawbook.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class MemoryTest {
    private static Memory memory(long id, String date) {
        return new Memory(id, 1, "/photo" + id + ".jpg", "", date);
    }

    @Test
    public void byDayGroupsSameDateInOrder() {
        List<List<Memory>> days = Memory.byDay(Arrays.asList(
                memory(1, "2026-12-10"), memory(2, "2026-12-10"), memory(3, "2026-12-01")));

        assertEquals(2, days.size());
        assertEquals(2, days.get(0).size());
        assertEquals("2026-12-01", days.get(1).get(0).date);
    }
}
