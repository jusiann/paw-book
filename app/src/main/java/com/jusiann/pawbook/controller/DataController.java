package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.util.ErrorMessages;

import org.json.JSONException;

import java.io.IOException;
import java.util.function.IntConsumer;

/**
 * Supabase tablolarıyla çalışan controller'ların (hayvan, olay) ortak tabanı:
 * giriş yapan kullanıcının anahtarıyla istek atar, yerel kopyaya erişim sağlar.
 */
abstract class DataController extends BaseController {

    protected final LocalDatabase database;
    private final AuthController authController;

    DataController(Context context) {
        authController = new AuthController(context);
        database = LocalDatabase.getInstance(context);
    }

    /**
     * Girişli istek atar. Arka planda çağrılmalı.
     * Oturum yoksa ya da sunucu hata döndürürse onError'ı çağırır ve null döner; çağıran yalnızca null'a bakar.
     */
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
}
