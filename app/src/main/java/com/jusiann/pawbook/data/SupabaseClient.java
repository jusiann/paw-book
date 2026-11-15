package com.jusiann.pawbook.data;

import com.jusiann.pawbook.BuildConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Supabase'e HttpURLConnection ile istek atan tek yer.
 * Adres ve publishable key local.properties'ten BuildConfig'e gelir.
 * Bağlantı kurulamazsa IOException fırlatır; sunucunun hata yanıtları (4xx, 5xx) Response içinde döner.
 */
public final class SupabaseClient {

    // UÇ NOKTALAR
    public static final String AUTH_SIGNUP = "/auth/v1/signup";
    public static final String AUTH_LOGIN = "/auth/v1/token?grant_type=password";
    public static final String AUTH_REFRESH = "/auth/v1/token?grant_type=refresh_token";
    public static final String AUTH_LOGOUT = "/auth/v1/logout";
    public static final String PETS = "/rest/v1/pets";
    public static final String EVENTS = "/rest/v1/events";

    private static final int TIMEOUT_MS = 15000;

    /** Sunucunun yanıtı: HTTP durum kodu ve gövde. */
    public static final class Response {

        public final int code;
        public final String body;

        Response(int code, String body) {
            this.code = code;
            this.body = body;
        }

        public boolean isSuccessful() {
            return code >= 200 && code < 300;
        }
    }

    private SupabaseClient() {
    }

    /**
     * İstek atar ve yanıtı döndürür. Arayüz thread'inde çağrılmamalı.
     * accessToken null ise istek girişsiz (yalnızca apikey ile) gider.
     */
    public static Response request(String method, String path, String jsonBody, String accessToken)
            throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(BuildConfig.SUPABASE_URL + path).openConnection();
        try {
            connection.setRequestMethod(method);
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY);
            connection.setRequestProperty("Accept", "application/json");
            if (accessToken != null)
                connection.setRequestProperty("Authorization", "Bearer " + accessToken);

            if (jsonBody != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                // Ekleme ve güncellemede Supabase kaydedilen satırı geri döndürsün
                connection.setRequestProperty("Prefer", "return=representation");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            return new Response(code, readAll(stream));
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null)
            return "";
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null)
                builder.append(line);
        }
        return builder.toString();
    }
}
