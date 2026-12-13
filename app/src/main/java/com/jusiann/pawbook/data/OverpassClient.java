package com.jusiann.pawbook.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class OverpassClient {
    private static final String[] ENDPOINTS = {
            "https://overpass-api.de/api/interpreter?data=",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter?data="};
    private static final String USER_AGENT = "PawBook-Android (ders projesi)";
    private static final int TIMEOUT_MS = 60000;
    private static final int MAX_RESULTS = 40;
    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    private OverpassClient() {
    }

    public static String findVets(double latitude, double longitude, int radiusMeters) throws IOException {
        String around = String.format(Locale.ROOT, "(around:%d,%.6f,%.6f)", radiusMeters, latitude, longitude);
        return query("[out:json][timeout:25];(node[\"amenity\"=\"veterinary\"]" + around
                + ";way[\"amenity\"=\"veterinary\"]" + around + ";);out center " + MAX_RESULTS + ";");
    }

    private static String query(String overpassQl) throws IOException {
        String encoded = URLEncoder.encode(overpassQl, StandardCharsets.UTF_8.name());
        IOException lastError = null;
        for (String endpoint : ENDPOINTS) {
            try {
                return get(new URL(endpoint + encoded));
            } catch (BusyException | SocketTimeoutException e) {
                lastError = e;
            }
        }
        throw lastError;
    }

    private static String get(URL url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            int code = connection.getResponseCode();
            if (code == HTTP_TOO_MANY_REQUESTS || code >= HttpURLConnection.HTTP_INTERNAL_ERROR)
                throw new BusyException(code);
            if (code != HttpURLConnection.HTTP_OK)
                throw new IOException("Overpass " + code);
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(

                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null)
                    body.append(line);
            }
            return body.toString();
        } finally {
            connection.disconnect();
        }
    }

    private static class BusyException extends IOException {
        BusyException(int code) {
            super("Overpass meşgul: " + code);
        }
    }
}
