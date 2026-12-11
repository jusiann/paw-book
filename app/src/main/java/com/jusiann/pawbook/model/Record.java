package com.jusiann.pawbook.model;

public abstract class Record {
    private final long id;

    protected Record(long id) {
        this.id = id;
    }

    public long getId() {
        return id;
    }

    public boolean isNew() {
        return id == 0;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "#" + id;
    }
}
