package com.jusiann.pawbook.util;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class PlaceNames {
    private static final int MAX_PARTS = 3;

    private PlaceNames() {
    }

    public static void describe(Context context, Location location, Consumer<String> onDescribed) {
        Handler main = new Handler(Looper.getMainLooper());
        String fallback = String.format(Locale.getDefault(), "%.4f, %.4f",
                location.getLatitude(), location.getLongitude());
        if (!Geocoder.isPresent()) {
            onDescribed.accept(fallback);
            return;
        }
        Geocoder geocoder = new Geocoder(context, Locale.getDefault());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1, new Geocoder.GeocodeListener() {
                @Override
                public void onGeocode(List<Address> addresses) {
                    main.post(() -> onDescribed.accept(nameOf(addresses, fallback)));
                }

                @Override
                public void onError(String message) {
                    main.post(() -> onDescribed.accept(fallback));
                }
            });
            return;
        }

        new Thread(() -> {
            String name = fallback;
            try {
                name = nameOf(findSync(geocoder, location), fallback);
            } catch (IOException ignored) {
            }
            String result = name;
            main.post(() -> onDescribed.accept(result));
        }).start();
    }

    @SuppressWarnings("deprecation")
    private static List<Address> findSync(Geocoder geocoder, Location location) throws IOException {
        return geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
    }

    private static String nameOf(List<Address> addresses, String fallback) {
        if (addresses == null || addresses.isEmpty())
            return fallback;
        Address address = addresses.get(0);
        String[] candidates = {
                address.getSubLocality() != null ? address.getSubLocality() : address.getThoroughfare(),
                address.getSubAdminArea() != null ? address.getSubAdminArea() : address.getLocality(),
                address.getAdminArea()};
        List<String> parts = new ArrayList<>();
        for (String part : candidates)
            if (part != null && !part.isEmpty() && !parts.contains(part) && parts.size() < MAX_PARTS)
                parts.add(part);
        return parts.isEmpty() ? fallback : String.join(", ", parts);
    }
}
