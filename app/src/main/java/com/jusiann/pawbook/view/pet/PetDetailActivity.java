package com.jusiann.pawbook.view.pet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.MemoryController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.ShareText;
import com.jusiann.pawbook.view.calendar.EventAdapter;
import com.jusiann.pawbook.view.calendar.EventFormActivity;
import com.jusiann.pawbook.view.common.BaseActivity;
import com.jusiann.pawbook.view.common.PetAvatar;
import com.jusiann.pawbook.view.common.SegmentedSwitch;
import com.jusiann.pawbook.view.memory.MemoriesActivity;
import com.jusiann.pawbook.view.memory.MemoryAdapter;
import com.jusiann.pawbook.view.memory.MemoryFormActivity;

import java.util.ArrayList;
import java.util.List;

public class PetDetailActivity extends BaseActivity {
    private static final String EXTRA_PET_ID = "petId";
    private static final int MEMORY_STRIP_SIZE = 3;
    private static final String STATE_EVENT_FILTER = "eventFilter";

    public static Intent newIntent(Context context, long petId) {
        return new Intent(context, PetDetailActivity.class).putExtra(EXTRA_PET_ID, petId);
    }

    private ImageView ivSpecies;
    private TextView tvName;
    private TextView tvSpecies;
    private TextView tvBreed;
    private TextView tvBirthDate;
    private TextView tvAge;
    private TextView tvWeight;
    private TextView tvNote;
    private View noteCard;
    private TextView tvEventsEmpty;
    private RecyclerView rvEvents;
    private SegmentedSwitch eventFilter;
    private MaterialButton btnAddEvent;
    private RecyclerView rvMemories;
    private TextView tvMemoriesEmpty;
    private MaterialButton btnAllMemories;
    private MaterialButton btnAddMemory;
    private MaterialButton btnShare;
    private MaterialButton btnBack;
    private MaterialButton btnEdit;
    private MaterialButton btnDelete;

    private PetController petController;
    private EventController eventController;
    private EventAdapter eventAdapter;
    private MemoryController memoryController;
    private MemoryAdapter memoryAdapter;
    private long petId;
    private Pet pet;
    private List<Event> petEvents = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_pet_detail, false);

        petController = new PetController(this);
        eventController = new EventController(this);
        memoryController = new MemoryController(this);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);

        bindViews();
        setupListeners();

        eventAdapter = new EventAdapter(this::openEventForm, this::completeEvent);
        eventFilter.setOnChanged(index -> renderEvents());
        if (savedInstanceState != null)
            eventFilter.setSelectedIndex(savedInstanceState.getInt(STATE_EVENT_FILTER));
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(eventAdapter);

        memoryAdapter = new MemoryAdapter(memory -> openMemories());
        rvMemories.setAdapter(memoryAdapter);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_EVENT_FILTER, eventFilter.getSelectedIndex());
    }

    private void bindViews() {
        ivSpecies = findViewById(R.id.ivSpecies);
        tvName = findViewById(R.id.tvName);
        tvSpecies = findViewById(R.id.tvSpecies);
        tvBreed = findViewById(R.id.tvBreed);
        tvBirthDate = findViewById(R.id.tvBirthDate);
        tvAge = findViewById(R.id.tvAge);
        tvWeight = findViewById(R.id.tvWeight);
        tvNote = findViewById(R.id.tvNote);
        noteCard = findViewById(R.id.noteCard);
        tvEventsEmpty = findViewById(R.id.tvEventsEmpty);
        rvEvents = findViewById(R.id.rvEvents);
        eventFilter = findViewById(R.id.eventFilter);
        btnAddEvent = findViewById(R.id.btnAddEvent);
        rvMemories = findViewById(R.id.rvMemories);
        tvMemoriesEmpty = findViewById(R.id.tvMemoriesEmpty);
        btnAllMemories = findViewById(R.id.btnAllMemories);
        btnAddMemory = findViewById(R.id.btnAddMemory);
        btnShare = findViewById(R.id.btnShare);
        btnBack = findViewById(R.id.btnBack);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(e -> finish());
        btnAddEvent.setOnClickListener(e -> openEventForm(null));
        btnAllMemories.setOnClickListener(e -> openMemories());
        btnAddMemory.setOnClickListener(e -> startActivity(MemoryFormActivity.newIntent(this, petId)));
        btnShare.setOnClickListener(e -> share());
        btnEdit.setOnClickListener(e -> openForm());
        btnDelete.setOnClickListener(e -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        eventAdapter.setWarnDays(new AppSettings(this).getWarnDays());
        petController.getPet(petId, this::showPet);
        loadEvents();
        memoryController.loadMemories(petId, this::showMemories);
    }

    private void loadEvents() {
        eventController.loadEvents(this::showEvents, messageRes -> showLoadError(messageRes, this::loadEvents));
    }

    private void showPet(Pet pet) {
        if (!isScreenAlive())
            return;
        if (pet == null) {
            finish();
            return;
        }
        this.pet = pet;
        PetAvatar.bind(ivSpecies, pet);
        tvName.setText(pet.getName());
        tvSpecies.setText(pet.getSpecies().getLabelRes());
        tvBreed.setText(pet.getBreed().isEmpty() ? getString(R.string.pet_no_breed) : pet.getBreed());
        tvBirthDate.setText(Dates.format(this, pet.getBirthDate()));
        tvAge.setText(Dates.formatAge(this, pet.getBirthDate()));
        tvWeight.setText(getString(R.string.pet_weight_value, Forms.formatDecimal(pet.getWeight())));
        tvNote.setText(pet.getNote());
        noteCard.setVisibility(pet.getNote().isEmpty() ? View.GONE : View.VISIBLE);
    }

    // MEMORIES
    private void showMemories(List<Memory> memories) {
        if (!isScreenAlive())
            return;
        memoryAdapter.setMemories(memories.subList(0, Math.min(MEMORY_STRIP_SIZE, memories.size())));
        tvMemoriesEmpty.setVisibility(memories.isEmpty() ? View.VISIBLE : View.GONE);
        btnAllMemories.setVisibility(memories.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openMemories() {
        startActivity(MemoriesActivity.newIntent(this, petId));
    }

    // SHARE
    private void share() {
        if (pet != null)
            startActivity(ShareText.chooser(this, ShareText.petSummary(this, pet, petEvents)));
    }

    // EVENTS
    private void showEvents(List<Event> allEvents) {
        if (!isScreenAlive())
            return;
        List<Event> events = new ArrayList<>();
        for (Event event : allEvents)
            if (event.getPetId() == petId)
                events.add(event);
        events.sort(Event.PENDING_FIRST);
        petEvents = events;
        renderEvents();
    }

    private void renderEvents() {
        boolean showDone = eventFilter.getSelectedIndex() == 1;
        List<Event> active = Event.withStatus(petEvents, false);
        List<Event> done = Event.withStatus(petEvents, true);
        eventFilter.setLabels(getString(R.string.events_tab_active, active.size()),
                getString(R.string.events_tab_done, done.size()));
        eventFilter.setVisibility(petEvents.isEmpty() ? View.GONE : View.VISIBLE);
        List<Event> visible = showDone ? done : active;
        eventAdapter.setEvents(visible);

        if (petEvents.isEmpty())
            tvEventsEmpty.setText(R.string.events_empty);
        else
            tvEventsEmpty.setText(showDone ? R.string.events_done_empty : R.string.events_active_empty);
        tvEventsEmpty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openEventForm(Event event) {
        startActivity(event == null
                ? EventFormActivity.newIntent(this, petId)
                : EventFormActivity.editIntent(this, event.getId()));
    }

    private void completeEvent(Event event) {
        eventController.completeEvent(event, messageRes -> {
            if (!isScreenAlive())
                return;
            Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
            eventController.loadEvents(this::showEvents, this::showError);
        }, this::showError);
    }

    private void openForm() {
        startActivity(PetFormActivity.editIntent(this, petId));
    }

    // DELETE
    private void confirmDelete() {
        AppDialog.confirm(this, R.drawable.ic_delete, R.string.pet_delete_title, R.string.pet_delete_message,
                R.string.btn_delete, this::delete);
    }

    private void delete() {
        btnDelete.setEnabled(false);
        petController.deletePet(petId, () -> {
            if (!isScreenAlive())
                return;
            Toast.makeText(this, R.string.pet_deleted, Toast.LENGTH_SHORT).show();
            finish();
        }, messageRes -> {
            if (!isScreenAlive())
                return;
            btnDelete.setEnabled(true);
            showError(messageRes);
        });
    }
}
