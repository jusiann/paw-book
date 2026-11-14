package com.jusiann.pawbook.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.jusiann.pawbook.model.User;

/**
 * Oturum bilgileri SharedPreferences'ta tutulur: Supabase anahtarları ve kullanıcının adı, e-postası.
 * Şifre hiçbir zaman saklanmaz.
 */
public class SessionStore {

    private static final String PREFS_NAME = "pawbook_session";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "name";

    // Anahtarın süresi dolmadan bu kadar saniye önce yenilenir
    private static final long EXPIRY_MARGIN_SECONDS = 60;

    private final SharedPreferences prefs;

    public SessionStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void save(String accessToken, String refreshToken, long expiresAt, User user) {
        prefs.edit()
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .putString(KEY_USER_ID, user.getId())
                .putString(KEY_EMAIL, user.getEmail())
                .putString(KEY_NAME, user.getName())
                .apply();
    }

    public boolean hasSession() {
        return getRefreshToken() != null;
    }

    public boolean isAccessTokenExpired() {
        long now = System.currentTimeMillis() / 1000;
        return now >= prefs.getLong(KEY_EXPIRES_AT, 0) - EXPIRY_MARGIN_SECONDS;
    }

    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public User getUser() {
        if (!hasSession())
            return null;
        return new User(
                prefs.getString(KEY_USER_ID, ""),
                prefs.getString(KEY_EMAIL, ""),
                prefs.getString(KEY_NAME, ""));
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
