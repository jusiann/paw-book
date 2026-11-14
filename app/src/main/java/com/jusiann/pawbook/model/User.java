package com.jusiann.pawbook.model;

/**
 * Giriş yapmış kullanıcı. Kimlik Supabase Auth'tan gelir.
 */
public class User {

    private final String id;
    private final String email;
    private final String name;

    public User(String id, String email, String name) {
        this.id = id;
        this.email = email;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    /** Ad boşsa e-postanın @ öncesini gösterir. */
    public String getDisplayName() {
        if (name != null && !name.isEmpty())
            return name;
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }
}
