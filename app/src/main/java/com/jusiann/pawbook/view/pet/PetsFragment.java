package com.jusiann.pawbook.view.pet;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.Transitions;
import com.jusiann.pawbook.view.common.TabFragment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PetsFragment extends TabFragment {
    private static final String ARG_NAME = "name";
    private static final String PREF_GRID = "home_grid";

    private TextView tvGreeting;
    private TextView tvPetCount;
    private RecyclerView rvPets;
    private View emptyState;
    private View emptySpace;
    private MaterialButton btnToggleView;
    private MaterialButton btnAddFirst;
    private FloatingActionButton fabAdd;

    private PetController petController;
    private EventController eventController;
    private PetAdapter adapter;
    private GridLayoutManager layoutManager;
    private LinearProgressIndicator piRefresh;
    private SharedPreferences prefs;
    private boolean grid;

    public PetsFragment() {
        super(R.layout.fragment_pets);
    }

    public static PetsFragment newInstance(String displayName) {
        PetsFragment fragment = new PetsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_NAME, displayName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context context = requireContext();
        petController = new PetController(context);
        eventController = new EventController(context);
        prefs = requireActivity().getPreferences(Context.MODE_PRIVATE);

        bindViews(view);
        setupListeners();

        Bundle args = getArguments();
        String name = args != null ? args.getString(ARG_NAME, "") : "";
        tvGreeting.setText(getString(R.string.home_greeting, name));

        // PET LIST
        adapter = new PetAdapter(this::openDetail);
        layoutManager = new GridLayoutManager(context, 1);
        rvPets.setLayoutManager(layoutManager);
        rvPets.setAdapter(adapter);
        applyViewMode(prefs.getBoolean(PREF_GRID, true));

        Transitions.revealOnce(this, null, tvGreeting, tvPetCount, rvPets);
    }

    private void bindViews(View view) {
        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvPetCount = view.findViewById(R.id.tvPetCount);
        rvPets = view.findViewById(R.id.rvPets);
        emptyState = view.findViewById(R.id.emptyState);
        emptySpace = view.findViewById(R.id.emptySpace);
        btnToggleView = view.findViewById(R.id.btnToggleView);
        piRefresh = view.findViewById(R.id.piRefresh);
        btnAddFirst = view.findViewById(R.id.btnAddFirst);
        fabAdd = view.findViewById(R.id.fabAdd);
    }

    private void setupListeners() {
        btnToggleView.setOnClickListener(e -> applyViewMode(!grid));
        btnAddFirst.setOnClickListener(e -> openForm());
        fabAdd.setOnClickListener(e -> openForm());
    }

    @Override
    public void onResume() {
        super.onResume();
        adapter.setWarnDays(new AppSettings(requireContext()).getWarnDays());
        loadData();
    }

    private void hideRefresh() {
        if (isViewAlive())
            piRefresh.setVisibility(View.INVISIBLE);
    }

    private void loadData() {
        if (!isViewAlive())
            return;
        piRefresh.setVisibility(View.VISIBLE);
        petController.loadPets(this::showPets, messageRes -> {
            hideRefresh();
            showLoadError(messageRes, this::loadData);
        }, this::hideRefresh);
        eventController.loadEvents(this::showNextEvents, messageRes -> {
        });
    }

    // LIST
    private void showPets(List<Pet> pets) {
        if (!isViewAlive())
            return;
        adapter.setPets(pets);
        tvPetCount.setText(getResources().getQuantityString(R.plurals.home_pet_count, pets.size(), pets.size()));
        boolean empty = pets.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptySpace.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvPets.setVisibility(empty ? View.GONE : View.VISIBLE);
        fabAdd.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showNextEvents(List<Event> events) {
        if (!isViewAlive())
            return;
        Map<Long, Event> nextEvents = new HashMap<>();
        for (Event event : events)
            if (!event.isDone())
                nextEvents.putIfAbsent(event.getPetId(), event);
        adapter.setNextEvents(nextEvents);
    }

    private void applyViewMode(boolean grid) {
        this.grid = grid;
        layoutManager.setSpanCount(getResources().getInteger(grid ? R.integer.home_grid_columns : R.integer.home_list_columns));
        adapter.setGrid(grid);
        btnToggleView.setIconResource(grid ? R.drawable.ic_list : R.drawable.ic_grid);
        prefs.edit().putBoolean(PREF_GRID, grid).apply();
    }

    // NAVIGATION
    private void openDetail(Pet pet) {
        startActivity(PetDetailActivity.newIntent(requireContext(), pet.getId()));
    }

    private void openForm() {
        startActivity(PetFormActivity.newIntent(requireContext()));
    }
}
