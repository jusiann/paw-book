package com.jusiann.pawbook.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Memory extends Record {
    // Aynı gün eklenen anılar tek grupta toplanır
    public static List<List<Memory>> byDay(List<Memory> memories) {
        Map<String, List<Memory>> days = new LinkedHashMap<>();
        for (Memory memory : memories)
            days.computeIfAbsent(memory.getDate(), key -> new ArrayList<>()).add(memory);
        return new ArrayList<>(days.values());
    }

    private final long petId;
    private final String photoPath;
    private final String note;
    private final String date;

    public Memory(long id, long petId, String photoPath, String note, String date) {
        super(id);
        this.petId = petId;
        this.photoPath = photoPath;
        this.note = note;
        this.date = date;
    }

    public long getPetId() {
        return petId;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public String getNote() {
        return note;
    }

    public String getDate() {
        return date;
    }

    @Override
    public String toString() {
        return super.toString() + " " + date;
    }
}
