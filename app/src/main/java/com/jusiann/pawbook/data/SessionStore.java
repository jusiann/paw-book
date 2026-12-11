package com.jusiann.pawbook.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.jusiann.pawbook.model.User;

public class SessionStore {
    private static final String PREFS_NAME = "pawbook_session";
    private static final String OWNER_PREFS_NAME = "pawbook_data_owner";
    private static final String KEY_OWNER_ID = "owner_id";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "name";

    private static final long EXPIRY_MARGIN_SECONDS = 60;
    private static final long MILLIS_PER_SECOND = 1000;

    private final SharedPreferences prefs;
    private final SharedPreferences ownerPrefs;

    public SessionStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ownerPrefs = context.getApplicationContext().getSharedPreferences(OWNER_PREFS_NAME, Context.MODE_PRIVATE);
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
        return nowSeconds() >= prefs.getLong(KEY_EXPIRES_AT, 0) - EXPIRY_MARGIN_SECONDS;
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

    // DATA OWNER
    public String getDataOwnerId() {
        return ownerPrefs.getString(KEY_OWNER_ID, null);
    }

    public void setDataOwnerId(String userId) {
        ownerPrefs.edit().putString(KEY_OWNER_ID, userId).apply();
    }

    public void clearDataOwner() {
        ownerPrefs.edit().clear().apply();
    }

    public static long nowSeconds() {
        return System.currentTimeMillis() / MILLIS_PER_SECOND;
    }
}
