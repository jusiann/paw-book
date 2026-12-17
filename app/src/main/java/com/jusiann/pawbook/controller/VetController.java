package com.jusiann.pawbook.controller;

import android.location.Location;
import android.util.Log;

import com.jusiann.pawbook.data.OverpassClient;
import com.jusiann.pawbook.model.Vet;
import com.jusiann.pawbook.util.ErrorMessages;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class VetController extends BaseController {
    private static final int RADIUS_METERS = 5000;
    private static final String TAG = "VetController";
    private static final long CACHE_MS = 5 * 60 * 1000;
    private static final float CACHE_DISTANCE_METERS = 200;
    private static List<Vet> cachedVets;
    private static double cachedLat;
    private static double cachedLon;
    private static long cachedAt;

    // SEARCH
    public void findNearby(double latitude, double longitude, Consumer<List<Vet>> onFound, IntConsumer onError) {
        List<Vet> cached = cached(latitude, longitude);
        if (cached != null) {
            onFound.accept(cached);
            return;
        }

        runInBackground(() -> {
            try {
                List<Vet> vets = parse(OverpassClient.findVets(latitude, longitude, RADIUS_METERS), latitude, longitude);
                Collections.sort(vets);
                remember(vets, latitude, longitude);
                runOnMain(() -> onFound.accept(vets));
            } catch (IOException | JSONException e) {
                Log.w(TAG, "Vet search failed", e);
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // CACHE
    private static synchronized List<Vet> cached(double latitude, double longitude) {
        if (cachedVets == null || System.currentTimeMillis() - cachedAt > CACHE_MS)
            return null;
        float[] moved = new float[1];
        Location.distanceBetween(cachedLat, cachedLon, latitude, longitude, moved);
        return moved[0] <= CACHE_DISTANCE_METERS ? cachedVets : null;
    }

    public static synchronized void clearCache() {
        cachedVets = null;
    }

    private static synchronized void remember(List<Vet> vets, double latitude, double longitude) {
        cachedVets = Collections.unmodifiableList(vets);
        cachedLat = latitude;
        cachedLon = longitude;
        cachedAt = System.currentTimeMillis();
    }

    // JSON
    private static List<Vet> parse(String json, double fromLat, double fromLon) throws JSONException {
        JSONArray elements = new JSONObject(json).getJSONArray("elements");
        List<Vet> vets = new ArrayList<>();
        for (int i = 0; i < elements.length(); i++)
            vets.add(fromJson(elements.getJSONObject(i), fromLat, fromLon));
        return vets;
    }

    private static Vet fromJson(JSONObject json, double fromLat, double fromLon) throws JSONException {
        JSONObject point = json.has("center") ? json.getJSONObject("center") : json;
        double lat = point.getDouble("lat");
        double lon = point.getDouble("lon");
        JSONObject tags = json.optJSONObject("tags");
        String name = tags == null ? "" : tags.optString("name", "");
        String street = tags == null ? "" : tags.optString("addr:street", "");
        String number = tags == null ? "" : tags.optString("addr:housenumber", "");
        String address = (street + " " + number).trim();
        float[] distance = new float[1];
        Location.distanceBetween(fromLat, fromLon, lat, lon, distance);
        return new Vet(name, address, lat, lon, distance[0]);
    }
}
