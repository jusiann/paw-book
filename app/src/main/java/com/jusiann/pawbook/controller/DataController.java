package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.notification.NotificationScheduler;
import com.jusiann.pawbook.util.ErrorMessages;
import com.jusiann.pawbook.widget.PetWidgetProvider;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;

abstract class DataController extends BaseController {
    private static final ExecutorService DATA = Executors.newSingleThreadExecutor();

    protected final LocalDatabase database;
    protected final NotificationScheduler reminders;
    private final AuthController authController;
    protected final Context appContext;

    DataController(Context context) {
        appContext = context.getApplicationContext();
        authController = new AuthController(context);
        database = LocalDatabase.getInstance(context);
        reminders = new NotificationScheduler(context);
    }

    @Override
    protected void runInBackground(Runnable task) {
        DATA.execute(task);
    }
    protected void runLocal(Runnable task) {
        super.runInBackground(task);
    }

    protected Response send(String method, String path, String jsonBody, IntConsumer onError)
            throws IOException, JSONException {
        String token = authController.getValidToken();
        if (token == null) {
            runOnMain(() -> onError.accept(R.string.err_session_expired));
            return null;
        }
        Response response = SupabaseClient.request(method, path, jsonBody, token);
        if (!response.isSuccessful()) {
            runOnMain(() -> onError.accept(ErrorMessages.of(response)));
            return null;
        }
        return response;
    }

    // Misafirin kayıtları Supabase'e gitmez, yalnızca SQLite'a yazılır
    protected boolean isGuest() {
        User user = authController.getCurrentUser();
        return user != null && user.isGuest();
    }

    // Misafirde id'yi sunucu değil telefon verir
    protected long newLocalId() {
        return System.currentTimeMillis();
    }

    protected void refreshWidgets() {
        PetWidgetProvider.updateAll(appContext);
    }
}
