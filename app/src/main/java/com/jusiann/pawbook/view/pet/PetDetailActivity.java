package com.jusiann.pawbook.view.pet;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Photos;
import com.jusiann.pawbook.view.calendar.EventAdapter;
import com.jusiann.pawbook.view.calendar.EventFormActivity;
import com.jusiann.pawbook.view.BaseActivity;
import com.jusiann.pawbook.view.PetAvatar;
import com.jusiann.pawbook.view.SegmentedSwitch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class PetDetailActivity extends BaseActivity {
    private static final int MEMORY_STRIP_SIZE = 3;
    private static final int MAX_SHARED_DONE_EVENTS = 5;
    private static final String STATE_EVENT_FILTER = "eventFilter";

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
        petId = getIntent().getLongExtra("petId", 0);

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

        btnBack.setOnClickListener(e -> finish());
        btnAddEvent.setOnClickListener(e -> openEventForm(null));
        btnAllMemories.setOnClickListener(e -> openMemories());
        btnAddMemory.setOnClickListener(e -> startActivity(new Intent(this, MemoryFormActivity.class).putExtra("petId", petId)));
        btnShare.setOnClickListener(e -> share());
        btnEdit.setOnClickListener(e -> openForm());
        btnDelete.setOnClickListener(e -> confirmDelete());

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
    protected void onResume() {
        super.onResume();
        eventAdapter.setWarnDays(new AppSettings(this).getWarnDays());
        petController.getPet(petId, this::showPet);
        loadEvents();
        petController.loadMemories(petId, this::showMemories);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_EVENT_FILTER, eventFilter.getSelectedIndex());
    }

    // DATA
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
        tvName.setText(pet.name);
        tvSpecies.setText(pet.species.getLabelRes());
        tvBreed.setText(pet.breed.isEmpty() ? getString(R.string.pet_no_breed) : pet.breed);
        tvBirthDate.setText(Dates.format(this, pet.birthDate));
        tvAge.setText(Dates.formatAge(this, pet.birthDate));
        tvWeight.setText(getString(R.string.pet_weight_value, Forms.formatDecimal(pet.weight)));
        tvNote.setText(pet.note);
        noteCard.setVisibility(pet.note.isEmpty() ? View.GONE : View.VISIBLE);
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
        startActivity(new Intent(this, MemoriesActivity.class).putExtra("petId", petId));
    }

    // SHARE
    private void share() {
        if (pet == null)
            return;
        StringBuilder text = new StringBuilder();
        text.append(getString(R.string.share_heading, pet.name)).append('\n');
        text.append(getString(R.string.pet_summary, pet.species.getLabel(this),
                Dates.formatAge(this, pet.birthDate)));
        if (!pet.breed.isEmpty())
            text.append(" · ").append(pet.breed);
        text.append(" · ").append(getString(R.string.pet_weight_value, Forms.formatDecimal(pet.weight)));
        StringBuilder upcoming = new StringBuilder();
        StringBuilder done = new StringBuilder();
        int doneCount = 0;
        for (Event event : petEvents) {
            String line = "- " + event.title + " (" + event.type.getLabel(this) + "), "
                    + Dates.formatDateTime(this, event.dateTime) + '\n';
            if (!event.done)
                upcoming.append(line);
            else if (doneCount++ < MAX_SHARED_DONE_EVENTS)
                done.append(line);
        }
        if (upcoming.length() > 0)
            text.append("\n\n").append(getString(R.string.share_upcoming)).append('\n').append(upcoming);
        if (done.length() > 0)
            text.append("\n").append(getString(R.string.share_done)).append('\n').append(done);
        if (!pet.note.isEmpty())
            text.append("\n").append(getString(R.string.hint_note)).append(": ").append(pet.note).append('\n');
        text.append("\n").append(getString(R.string.share_footer));
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text.toString());
        startActivity(Intent.createChooser(send, getString(R.string.share_summary)));
    }

    // EVENTS
    private void showEvents(List<Event> allEvents) {
        if (!isScreenAlive())
            return;
        List<Event> events = new ArrayList<>();
        for (Event event : allEvents)
            if (event.petId == petId)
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
                ? new Intent(this, EventFormActivity.class).putExtra("petId", petId)
                : new Intent(this, EventFormActivity.class).putExtra("eventId", event.id));
    }

    private void completeEvent(Event event) {
        eventController.completeEvent(event, messageRes -> {
            if (!isScreenAlive())
                return;
            AppToast.show(this, messageRes);
            eventController.loadEvents(this::showEvents, this::showError);
        }, this::showError);
    }

    private void openForm() {
        startActivity(new Intent(this, PetFormActivity.class).putExtra("petId", petId));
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
            AppToast.show(this, R.drawable.ic_delete, R.string.pet_deleted);
            finish();
        }, messageRes -> {
            if (!isScreenAlive())
                return;
            btnDelete.setEnabled(true);
            showError(messageRes);
        });
    }

    static class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.MemoryViewHolder> {
        private final List<Memory> memories = new ArrayList<>();
        private final Consumer<Memory> onClick;

        public MemoryAdapter(Consumer<Memory> onClick) {
            this.onClick = onClick;
        }

        public void setMemories(List<Memory> newMemories) {
            memories.clear();
            memories.addAll(newMemories);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public MemoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new MemoryViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_memory_thumb, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
            Memory memory = memories.get(position);
            Photos.loadInto(holder.ivPhoto, memory.photoPath,
                    holder.itemView.getResources().getDimensionPixelSize(R.dimen.memory_thumb));
            holder.itemView.setOnClickListener(e -> onClick.accept(memory));
        }

        @Override
        public int getItemCount() {
            return memories.size();
        }

        static class MemoryViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivPhoto;

            MemoryViewHolder(View itemView) {
                super(itemView);
                ivPhoto = itemView.findViewById(R.id.ivPhoto);
            }
        }
    }
}
