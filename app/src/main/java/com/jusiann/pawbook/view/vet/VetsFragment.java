package com.jusiann.pawbook.view.vet;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.VetController;
import com.jusiann.pawbook.model.Vet;
import com.jusiann.pawbook.util.PlaceNames;
import com.jusiann.pawbook.util.Transitions;
import com.jusiann.pawbook.view.common.TabFragment;

import java.util.List;
import java.util.Locale;

public class VetsFragment extends TabFragment {
    private static final long LOCATION_TIMEOUT_MS = 15000;

    private View stateCard;
    private View stateSpace;
    private ProgressBar pbLoading;
    private TextView tvState;
    private MaterialButton btnAction;
    private RecyclerView rvVets;
    private TextView tvLocation;
    private MaterialButton btnRefresh;

    private VetController vetController;
    private VetAdapter adapter;
    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CancellationSignal locationRequest;
    private int searchId;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isViewAlive())
                    return;
                if (granted)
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

        bindViews(view);
        adapter = new VetAdapter(this::openMap);
        rvVets.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvVets.setAdapter(adapter);

        Transitions.revealOnce(this, rvVets, view.findViewById(R.id.tvTitle), view.findViewById(R.id.tvSubtitle), stateCard);
        if (hasPermission())
            locate();
        else if (savedInstanceState == null)
            requestPermission();
        else
            showPermissionNeeded();
    }

    private void requestPermission() {
        showLoading(R.string.vets_locating);
        permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void bindViews(View view) {
        stateCard = view.findViewById(R.id.stateCard);
        stateSpace = view.findViewById(R.id.stateSpace);
        pbLoading = view.findViewById(R.id.pbLoading);
        tvState = view.findViewById(R.id.tvState);
        btnAction = view.findViewById(R.id.btnAction);
        rvVets = view.findViewById(R.id.rvVets);
        tvLocation = view.findViewById(R.id.tvLocation);
        btnRefresh = view.findViewById(R.id.btnRefresh);
        btnRefresh.setOnClickListener(e -> refresh());
    }

    private void refresh() {
        VetController.clearCache();
        locate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cancelLocationRequest();
        searchId++;
    }

    // LOCATION
    private boolean hasPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void locate() {
        if (!hasPermission()) {
            showPermissionNeeded();
            return;
        }
        searchId++;
        setLocationText(getString(R.string.vets_locating));
        String provider = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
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
        PlaceNames.describe(requireContext(), location, name -> {
            if (id == searchId && isViewAlive())
                setLocationText(name);
        });
        showLoading(R.string.vets_searching);
        vetController.findNearby(location.getLatitude(), location.getLongitude(), vets -> {
            if (id == searchId && isViewAlive())
                showVets(vets);
        }, messageRes -> {
            if (id == searchId && isViewAlive())
                showMessage(R.string.vets_error, true);
        });
    }

    private void setLocationText(String place) {
        tvLocation.setText(place);
    }

    private void showVets(List<Vet> vets) {
        if (vets.isEmpty()) {
            showMessage(R.string.vets_empty, true);
            return;
        }
        adapter.setVets(vets);
        stateCard.setVisibility(View.GONE);
        stateSpace.setVisibility(View.GONE);
        rvVets.setVisibility(View.VISIBLE);
        rvVets.scheduleLayoutAnimation();
    }

    private void openMap(Vet vet) {
        String label = vet.getName().isEmpty() ? getString(R.string.vets_unnamed) : vet.getName();
        Uri uri = Uri.parse(String.format(Locale.ROOT, "geo:%f,%f?q=%f,%f(%s)", vet.getLatitude(),
                vet.getLongitude(), vet.getLatitude(), vet.getLongitude(), Uri.encode(label)));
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

    private void showLoading(int messageRes) {
        showState(true, messageRes, 0, null);
    }

    private void showMessage(int messageRes, boolean retry) {
        showState(false, messageRes, retry ? R.string.vets_retry : 0, this::locate);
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
}
