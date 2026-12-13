package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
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
    // Tek iş parçacığı: yenileme (replace) ile kayıt iç içe geçmez
    @Override
    protected void runInBackground(Runnable task) {
        DATA.execute(task);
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

    protected void refreshWidgets() {
        PetWidgetProvider.updateAll(appContext);
    }
}
