package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SessionStore;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.notification.NotificationScheduler;
import com.jusiann.pawbook.util.ErrorMessages;
import com.jusiann.pawbook.util.PetPhotos;
import com.jusiann.pawbook.util.Photos;
import com.jusiann.pawbook.widget.PetWidgetProvider;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class AuthController extends BaseController {
    private static final long DEFAULT_EXPIRES_IN_SECONDS = 3600;
    private static final Object REFRESH_LOCK = new Object();
    private final SessionStore session;
    private final LocalDatabase database;
    private final NotificationScheduler reminders;
    private final Context context;

    public AuthController(Context context) {
        this.context = context.getApplicationContext();
        session = new SessionStore(context);
        database = LocalDatabase.getInstance(context);
        reminders = new NotificationScheduler(context);
    }

    public User getCurrentUser() {
        return session.getUser();
    }

    // REGISTER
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

    // SIGN IN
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

    // RESTORE SESSION
    public void restoreSession(Consumer<Boolean> onResult) {
        runInBackground(() -> {
            boolean loggedIn;
            try {
                loggedIn = getValidToken() != null;
            } catch (IOException e) {
                loggedIn = session.hasSession();
            } catch (JSONException e) {
                loggedIn = false;
            }
            boolean result = loggedIn;
            runOnMain(() -> onResult.accept(result));
        });
    }

    // SIGN OUT
    public void logout(Runnable onDone) {
        runInBackground(() -> {
            try {
                if (session.hasSession())
                    SupabaseClient.request("POST", SupabaseClient.AUTH_LOGOUT, null, session.getAccessToken());
            } catch (IOException ignored) { }
            reminders.cancelAll();
            session.clear();
            session.clearDataOwner();
            database.clear();
            Photos.deleteAll(context);
            PetPhotos.deleteAll(context);
            PetWidgetProvider.updateAll(context);
            runOnMain(onDone);
        });
    }

    // TOKEN
    String getValidToken() throws IOException, JSONException {
        synchronized (REFRESH_LOCK) {
            if (!session.hasSession())
                return null;
            if (!session.isAccessTokenExpired())
                return session.getAccessToken();

            JSONObject body = new JSONObject().put("refresh_token", session.getRefreshToken());
            Response response = SupabaseClient.request("POST", SupabaseClient.AUTH_REFRESH, body.toString(), null);
            // Yalnızca anahtar gerçekten geçersizse çıkış yaptır; 429 gibi geçici hatalar oturumu silmez
            if (response.code == HttpURLConnection.HTTP_BAD_REQUEST || response.code == HttpURLConnection.HTTP_UNAUTHORIZED) {
                session.clear();
                return null;
            }
            if (!response.isSuccessful())
                throw new IOException("Auth server error " + response.code);
            saveSession(new JSONObject(response.body));
            return session.getAccessToken();
        }
    }

    // SESSION
    private void startSession(JSONObject json) throws JSONException {
        String userId = json.getJSONObject("user").getString("id");
        if (!userId.equals(session.getDataOwnerId())) {
            reminders.cancelAll();
            database.clear();
            Photos.deleteAll(context);
            PetPhotos.deleteAll(context);
            session.setDataOwnerId(userId);
        }
        saveSession(json);
    }

    private void saveSession(JSONObject json) throws JSONException {
        JSONObject userJson = json.getJSONObject("user");
        JSONObject metadata = userJson.optJSONObject("user_metadata");
        User user = new User(
                userJson.getString("id"),
                userJson.optString("email", ""),
                metadata != null ? metadata.optString("name", "") : "");

        long expiresAt = json.optLong("expires_at",
                SessionStore.nowSeconds() + json.optLong("expires_in", DEFAULT_EXPIRES_IN_SECONDS));
        session.save(json.getString("access_token"), json.getString("refresh_token"), expiresAt, user);
    }
}
