package com.jusiann.pawbook.model;

public class User {
    public final String id;
    public final String email;
    public final String name;

    public User(String id, String email, String name) {
        this.id = id;
        this.email = email;
        this.name = name;
    }

    public static final String GUEST_ID = "guest";

    // Misafirin hesabı yok; verisi yalnızca bu telefondaki SQLite'ta durur
    public boolean isGuest() {
        return GUEST_ID.equals(id);
    }

    public String getDisplayName() {
        if (name != null && !name.isEmpty())
            return name;
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }
}
