package com.jusiann.pawbook.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.EventStatus;
import com.jusiann.pawbook.util.Forms;

import java.util.ArrayList;
import java.util.List;

/**
 * Hayvan detayı: bilgiler, not, olaylar, düzenleme ve silme. Hayvanın id'si Intent ile gelir (EXTRA_PET_ID).
 */
public class PetDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "petId";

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
    private MaterialButton btnAddEvent;
    private MaterialButton btnBack;
    private MaterialButton btnEdit;
    private MaterialButton btnDelete;

    private PetController petController;
    private EventController eventController;
    private EventAdapter eventAdapter;
    private long petId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pet_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        petController = new PetController(this);
        eventController = new EventController(this);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);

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
        btnAddEvent = findViewById(R.id.btnAddEvent);
        btnBack = findViewById(R.id.btnBack);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);

        eventAdapter = new EventAdapter(this::openEventForm, this::completeEvent);
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(eventAdapter);

        btnBack.setOnClickListener(e -> finish());
        btnAddEvent.setOnClickListener(e -> openEventForm(null));
        btnEdit.setOnClickListener(e -> openForm());
        btnDelete.setOnClickListener(e -> confirmDelete());
    }

    // Düzenlemeden ve olay formundan dönünce bilgiler yenilensin diye her onResume'da okunur
    @Override
    protected void onResume() {
        super.onResume();
        petController.getPet(petId, this::showPet);
        eventController.loadEvents(this::showEvents, this::showError);
    }

    private void showPet(Pet pet) {
        if (pet == null) {
            finish();
            return;
        }
        ivSpecies.setImageResource(pet.getSpecies().getIconRes());
        tvName.setText(pet.getName());
        tvSpecies.setText(pet.getSpecies().getLabelRes());
        tvBreed.setText(pet.getBreed().isEmpty() ? getString(R.string.pet_no_breed) : pet.getBreed());
        tvBirthDate.setText(Dates.format(this, pet.getBirthDate()));
        tvAge.setText(Dates.formatAge(this, pet.getBirthDate()));
        tvWeight.setText(getString(R.string.pet_weight_value, Forms.formatDecimal(pet.getWeight())));
        tvNote.setText(pet.getNote());
        noteCard.setVisibility(pet.getNote().isEmpty() ? View.GONE : View.VISIBLE);
    }

    // OLAYLAR
    private void showEvents(List<Event> allEvents) {
        List<Event> events = new ArrayList<>();
        for (Event event : allEvents)
            if (event.getPetId() == petId)
                events.add(event);
        eventAdapter.setEvents(EventStatus.pendingFirst(events));
        tvEventsEmpty.setVisibility(events.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** event null ise bu hayvana yeni olay eklenir, değilse o olay düzenlenir. */
    private void openEventForm(Event event) {
        Intent intent = new Intent(this, EventFormActivity.class);
        if (event == null)
            intent.putExtra(EventFormActivity.EXTRA_PET_ID, petId);
        else
            intent.putExtra(EventFormActivity.EXTRA_EVENT_ID, event.getId());
        startActivity(intent);
    }

    private void completeEvent(Event event) {
        eventController.completeEvent(event, () -> {
            boolean repeats = event.getRepeatType() != RepeatType.NONE;
            Toast.makeText(this, repeats ? R.string.event_completed_repeat : R.string.event_completed,
                    Toast.LENGTH_SHORT).show();
            eventController.loadEvents(this::showEvents, this::showError);
        }, this::showError);
    }

    private void showError(int messageRes) {
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    private void openForm() {
        Intent intent = new Intent(this, PetFormActivity.class);
        intent.putExtra(PetFormActivity.EXTRA_PET_ID, petId);
        startActivity(intent);
    }

    // SİLME
    private void confirmDelete() {
        AppDialog.confirm(this, R.drawable.ic_delete, R.string.pet_delete_title, R.string.pet_delete_message,
                R.string.btn_delete, this::delete);
    }

    private void delete() {
        btnDelete.setEnabled(false);
        petController.deletePet(petId, () -> {
            Toast.makeText(this, R.string.pet_deleted, Toast.LENGTH_SHORT).show();
            finish();
        }, messageRes -> {
            btnDelete.setEnabled(true);
            showError(messageRes);
        });
    }
}
