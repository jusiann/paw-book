package com.jusiann.pawbook.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Memory {
    public final long id;
    // Aynı gün eklenen anılar tek grupta toplanır
    public static List<List<Memory>> byDay(List<Memory> memories) {
        Map<String, List<Memory>> days = new LinkedHashMap<>();
        for (Memory memory : memories)
            days.computeIfAbsent(memory.date, key -> new ArrayList<>()).add(memory);
        return new ArrayList<>(days.values());
    }

    public final long petId;
    public final String photoPath;
    public final String note;
    public final String date;

    public Memory(long id, long petId, String photoPath, String note, String date) {
        this.id = id;
        this.petId = petId;
        this.photoPath = photoPath;
        this.note = note;
        this.date = date;
    }
}
