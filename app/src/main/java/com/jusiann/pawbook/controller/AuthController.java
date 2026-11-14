package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SessionStore;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.util.ErrorMessages;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Kayıt, giriş, oturum yenileme ve çıkış (Supabase Auth).
 * Sonuçlar arayüz thread'inde teslim edilir; hata olursa gösterilecek mesajın kaynak id'si verilir.
 */
public class AuthController extends BaseController {

    private final SessionStore session;
    private final LocalDatabase database;

    public AuthController(Context context) {
        session = new SessionStore(context);
        database = LocalDatabase.getInstance(context);
    }

    public User getCurrentUser() {
        return session.getUser();
    }

    // KAYIT
    /** onSuccess'e true gelirse oturum açıldı, false gelirse kullanıcının giriş yapması gerekiyor (e-posta onayı açıksa). */
    public void register(String name, String email, String password, Consumer<Boolean> onSuccess, IntConsumer onError) {
        runInBackground(() -> {
            try {
                JSONObject body = new JSONObject()
                        .put("email", email)
                        .put("password", password)
                        .put("data", new JSONObject().put("name", name));
                Response response = SupabaseClient.request("POST", SupabaseClient.AUTH_SIGNUP, body.toString(), null);
                if (!response.isSuccessful()) {
                    runOnMain(() -> onError.accept(ErrorMessages.of(response)));
                    return;
                }
                JSONObject json = new JSONObject(response.body);
                boolean loggedIn = json.has("access_token");
                if (loggedIn)
                    startSession(json);
                runOnMain(() -> onSuccess.accept(loggedIn));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // GİRİŞ
    public void login(String email, String password, Runnable onSuccess, IntConsumer onError) {
        runInBackground(() -> {
            try {
                JSONObject body = new JSONObject()
                        .put("email", email)
                        .put("password", password);
                Response response = SupabaseClient.request("POST", SupabaseClient.AUTH_LOGIN, body.toString(), null);
                if (!response.isSuccessful()) {
                    runOnMain(() -> onError.accept(ErrorMessages.of(response)));
                    return;
                }
                startSession(new JSONObject(response.body));
                runOnMain(onSuccess);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // OTURUMU GERİ YÜKLE
    /** Açılışta çağrılır. onResult'a oturum geçerliyse true gelir. */
    public void restoreSession(Consumer<Boolean> onResult) {
        runInBackground(() -> {
            boolean loggedIn;
            try {
                loggedIn = getValidToken() != null;
            } catch (IOException e) {
                // İnternet yoksa kayıtlı oturumla devam edilir, ekranlar yerel veriyi gösterir
                loggedIn = session.hasSession();
            } catch (JSONException e) {
                loggedIn = false;
            }
            boolean result = loggedIn;
            runOnMain(() -> onResult.accept(result));
        });
    }

    // ÇIKIŞ
    public void logout(Runnable onDone) {
        runInBackground(() -> {
            try {
                if (session.hasSession())
                    SupabaseClient.request("POST", SupabaseClient.AUTH_LOGOUT, null, session.getAccessToken());
            } catch (IOException ignored) {
                // Sunucuya ulaşılamasa da telefondaki oturum silinir
            }
            session.clear();
            database.clear();
            runOnMain(onDone);
        });
    }

    /**
     * Geçerli erişim anahtarını döndürür, süresi dolduysa önce yeniler. Arka planda çağrılmalı.
     * Oturum yoksa ya da yenilenemiyorsa null döner.
     */
    String getValidToken() throws IOException, JSONException {
        if (!session.hasSession())
            return null;
        if (!session.isAccessTokenExpired())
            return session.getAccessToken();

        JSONObject body = new JSONObject().put("refresh_token", session.getRefreshToken());
        Response response = SupabaseClient.request("POST", SupabaseClient.AUTH_REFRESH, body.toString(), null);
        if (!response.isSuccessful()) {
            session.clear();
            return null;
        }
        saveSession(new JSONObject(response.body));
        return session.getAccessToken();
    }

    /** Yeni giriş: önceki hesabın yerel verisi kalmasın diye yerel kopya temizlenir. */
    private void startSession(JSONObject json) throws JSONException {
        database.clear();
        saveSession(json);
    }

    private void saveSession(JSONObject json) throws JSONException {
        JSONObject userJson = json.getJSONObject("user");
        JSONObject metadata = userJson.optJSONObject("user_metadata");
        User user = new User(
                userJson.getString("id"),
                userJson.optString("email", ""),
                metadata != null ? metadata.optString("name", "") : "");

        long now = System.currentTimeMillis() / 1000;
        long expiresAt = json.optLong("expires_at", now + json.optLong("expires_in", 3600));
        session.save(json.getString("access_token"), json.getString("refresh_token"), expiresAt, user);
    }
}
