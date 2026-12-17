package com.jusiann.pawbook.view.vet;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.VetController;
import com.jusiann.pawbook.model.Vet;
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.TabFragment;

import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class VetsFragment extends TabFragment {
    private static final long LOCATION_TIMEOUT_MS = 15000;
    private static boolean askedPrecise;
    // Sekme değişince son sonuç kaybolmasın
    private static List<Vet> lastVets;
    private static String lastPlace;

    private View stateCard;
    private View stateSpace;
    private ProgressBar pbLoading;
    private TextView tvState;
    private MaterialButton btnAction;
    private RecyclerView rvVets;
    private TextView tvSubtitle;
    private TextView tvLocation;
    private MaterialButton btnLocate;

    private VetController vetController;
    private VetAdapter adapter;
    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CancellationSignal locationRequest;
    private int searchId;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                if (!isViewAlive())
                    return;
                if (hasPermission())
                    locate();
                else
                    showPermissionNeeded();
            });

    public VetsFragment() {
        super(R.layout.fragment_vets);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vetController = new VetController();
        locationManager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);

        stateCard = view.findViewById(R.id.stateCard);
        stateSpace = view.findViewById(R.id.stateSpace);
        pbLoading = view.findViewById(R.id.pbLoading);
        tvState = view.findViewById(R.id.tvState);
        btnAction = view.findViewById(R.id.btnAction);
        rvVets = view.findViewById(R.id.rvVets);
        tvSubtitle = view.findViewById(R.id.tvSubtitle);
        tvLocation = view.findViewById(R.id.tvLocation);
        btnLocate = view.findViewById(R.id.btnLocate);

        btnLocate.setOnClickListener(e -> findMine());
        adapter = new VetAdapter(this::openMap);
        rvVets.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvVets.setAdapter(adapter);

        Animations.revealOnce(this, rvVets, view.findViewById(R.id.tvTitle), tvSubtitle, stateCard);

        // Kullanıcı butona basmadan arama yapılmaz
        if (lastVets == null) {
            showIdle();
        } else {
            setLocationText(lastPlace);
            showVets(lastVets);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cancelLocationRequest();
        searchId++;
    }

    // ACTIONS
    // Yalnızca yaklaşık konum verilmişse bir kez hassas konum istenir
    private void findMine() {
        if (!hasPermission() || (!isGranted(Manifest.permission.ACCESS_FINE_LOCATION) && !askedPrecise)) {
            askedPrecise = true;
            requestPermission();
            return;
        }
        VetController.clearCache();
        locate();
    }

    private void stop() {
        cancelLocationRequest();
        searchId++;
        lastVets = null;
        showIdle();
    }

    private void requestPermission() {
        showLoading(R.string.vets_locating);
        permissionLauncher.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    // LOCATION
    private boolean hasPermission() {
        return isGranted(Manifest.permission.ACCESS_FINE_LOCATION) || isGranted(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private boolean isGranted(String permission) {
        return ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void locate() {
        if (!hasPermission()) {
            showPermissionNeeded();
            return;
        }
        searchId++;
        tvSubtitle.setText(R.string.vets_subtitle);
        setLocationText(getString(R.string.vets_locating));
        // Hassas konum varsa GPS kullanılır
        boolean precise = isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
                && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        String provider = precise || !locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        if (!locationManager.isProviderEnabled(provider)) {
            setLocationText(getString(R.string.vets_location_unknown));
            showMessage(R.string.vets_no_location, true);
            return;
        }
        showLoading(R.string.vets_locating);
        cancelLocationRequest();
        locationRequest = new CancellationSignal();
        handler.postDelayed(this::useLastKnownLocation, LOCATION_TIMEOUT_MS);
        try {
            LocationManagerCompat.getCurrentLocation(locationManager, provider, locationRequest,
                    ContextCompat.getMainExecutor(requireContext()), location -> {
                        handler.removeCallbacksAndMessages(null);
                        if (!isViewAlive())
                            return;
                        if (location != null)
                            search(location);
                        else
                            useLastKnownLocation();
                    });
        } catch (SecurityException e) {
            showPermissionNeeded();
        }
    }

    private void useLastKnownLocation() {
        cancelLocationRequest();
        try {
            Location last = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (last == null)
                last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last != null) {
                search(last);
            } else {
                setLocationText(getString(R.string.vets_location_unknown));
                showMessage(R.string.vets_no_location, true);
            }
        } catch (SecurityException e) {
            showPermissionNeeded();
        }
    }

    private void cancelLocationRequest() {
        handler.removeCallbacksAndMessages(null);
        if (locationRequest != null)
            locationRequest.cancel();
        locationRequest = null;
    }

    // SEARCH
    private void search(Location location) {
        int id = searchId;
        Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
        new Thread(() -> {
            String name = placeName(geocoder, location);
            handler.post(() -> {
                if (id == searchId && isViewAlive()) {
                    lastPlace = name;
                    setLocationText(name);
                }
            });
        }).start();
        showLoading(R.string.vets_searching);
        vetController.findNearby(location.getLatitude(), location.getLongitude(), vets -> {
            if (id == searchId && isViewAlive())
                showVets(vets);
        }, messageRes -> {
            if (id == searchId && isViewAlive())
                showMessage(R.string.vets_error, true);
        });
    }

    // Mahalle, ilçe ve il adı; bulunamazsa koordinat yazılır
    @SuppressWarnings("deprecation")
    private static String placeName(Geocoder geocoder, Location location) {
        String fallback = String.format(Locale.getDefault(), "%.4f, %.4f", location.getLatitude(), location.getLongitude());
        List<Address> addresses;
        try {
            addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
        } catch (IOException | IllegalArgumentException e) {
            return fallback;
        }
        if (addresses == null || addresses.isEmpty())
            return fallback;
        Address address = addresses.get(0);
        String[] candidates = {
                address.getSubLocality() != null ? address.getSubLocality() : address.getThoroughfare(),
                address.getSubAdminArea() != null ? address.getSubAdminArea() : address.getLocality(),
                address.getAdminArea()};
        List<String> parts = new ArrayList<>();
        for (String part : candidates)
            if (part != null && !part.isEmpty() && !parts.contains(part))
                parts.add(part);
        return parts.isEmpty() ? fallback : String.join(", ", parts);
    }

    private void setLocationText(String place) {
        tvLocation.setText(place);
    }

    private void showVets(List<Vet> vets) {
        if (vets.isEmpty()) {
            showMessage(R.string.vets_empty, true);
            return;
        }
        lastVets = vets;
        adapter.setVets(vets);
        stateCard.setVisibility(View.GONE);
        stateSpace.setVisibility(View.GONE);
        rvVets.setVisibility(View.VISIBLE);
        rvVets.scheduleLayoutAnimation();
    }

    private void openMap(Vet vet) {
        String label = vet.name.isEmpty() ? getString(R.string.vets_unnamed) : vet.name;
        Uri uri = Uri.parse(String.format(Locale.ROOT, "geo:%f,%f?q=%f,%f(%s)", vet.latitude,
                vet.longitude, vet.latitude, vet.longitude, Uri.encode(label)));
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        if (intent.resolveActivity(requireContext().getPackageManager()) != null)
            startActivity(intent);
        else
            showError(R.string.vets_no_map);
    }

    // STATES
    private void showPermissionNeeded() {
        setLocationText(getString(R.string.vets_location_no_permission));

        showState(false, R.string.vets_permission, R.string.vets_permission_button,
                this::requestPermission);
    }

    private void showIdle() {
        searchId++;
        tvSubtitle.setText(R.string.vets_subtitle);
        setLocationText(getString(R.string.vets_location_idle));
        showState(false, R.string.vets_idle, R.string.vets_find, this::findMine);
    }

    private void showLoading(int messageRes) {
        showState(true, messageRes, R.string.vets_stop, this::stop);
    }

    private void showMessage(int messageRes, boolean retry) {
        showState(false, messageRes, retry ? R.string.vets_retry : 0, this::findMine);
    }

    private void showState(boolean loading, int messageRes, int buttonRes, Runnable action) {
        rvVets.setVisibility(View.GONE);
        stateSpace.setVisibility(View.VISIBLE);
        stateCard.setVisibility(View.VISIBLE);
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        tvState.setText(messageRes);
        btnAction.setVisibility(buttonRes == 0 ? View.GONE : View.VISIBLE);
        if (buttonRes != 0) {
            btnAction.setText(buttonRes);
            btnAction.setOnClickListener(e -> action.run());
        }
    }

    static class VetAdapter extends RecyclerView.Adapter<VetAdapter.VetViewHolder> {
        private static final int METERS_PER_KM = 1000;

        private final List<Vet> vets = new ArrayList<>();
        private final Consumer<Vet> onOpenMap;

        public VetAdapter(Consumer<Vet> onOpenMap) {
            this.onOpenMap = onOpenMap;
        }

        public void setVets(List<Vet> newVets) {
            vets.clear();
            vets.addAll(newVets);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vet, parent, false);
            return new VetViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull VetViewHolder holder, int position) {
            Vet vet = vets.get(position);
            Context context = holder.itemView.getContext();
            holder.tvVetName.setText(vet.name.isEmpty() ? context.getString(R.string.vets_unnamed) : vet.name);
            holder.tvVetAddress.setText(vet.address);
            holder.tvVetAddress.setVisibility(vet.address.isEmpty() ? View.GONE : View.VISIBLE);
            holder.tvDistance.setText(formatDistance(context, vet.distanceMeters));
            holder.btnMap.setOnClickListener(e -> onOpenMap.accept(vet));
            holder.itemView.setOnClickListener(e -> onOpenMap.accept(vet));
        }

        private static String formatDistance(Context context, float meters) {
            if (meters < METERS_PER_KM)
                return context.getString(R.string.distance_m, Math.round(meters));
            return context.getString(R.string.distance_km, new DecimalFormat("0.0").format(meters / METERS_PER_KM));
        }

        @Override
        public int getItemCount() {
            return vets.size();
        }

        static class VetViewHolder extends RecyclerView.ViewHolder {
            final TextView tvVetName;
            final TextView tvVetAddress;
            final TextView tvDistance;
            final MaterialButton btnMap;

            VetViewHolder(View itemView) {
                super(itemView);
                tvVetName = itemView.findViewById(R.id.tvVetName);
                tvVetAddress = itemView.findViewById(R.id.tvVetAddress);
                tvDistance = itemView.findViewById(R.id.tvDistance);
                btnMap = itemView.findViewById(R.id.btnMap);
            }
        }
    }
}
