package com.jusiann.pawbook.model;

public class Memory extends Record {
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
