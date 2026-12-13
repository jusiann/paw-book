package com.jusiann.pawbook.view.calendar;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventType;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Validators;
import com.jusiann.pawbook.view.common.FormActivity;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class EventFormActivity extends FormActivity {
    private static final String EXTRA_PET_ID = "petId";
    private static final String EXTRA_EVENT_ID = "eventId";

    public static Intent newIntent(Context context, long petId) {
        return new Intent(context, EventFormActivity.class).putExtra(EXTRA_PET_ID, petId);
    }

    public static Intent editIntent(Context context, long eventId) {
        return new Intent(context, EventFormActivity.class).putExtra(EXTRA_EVENT_ID, eventId);
    }

    private static final String STATE_PET_ID = "petId";
    private static final String STATE_DATE = "date";
    private static final String STATE_HOUR = "hour";
    private static final String STATE_MINUTE = "minute";
    private static final String STATE_DONE = "done";

    private static final int DEFAULT_HOUR = 10;

    private TextInputLayout tilEventTitle;
    private TextInputLayout tilDate;
    private TextInputLayout tilTime;
    private TextInputEditText etEventTitle;
    private TextInputEditText etDate;
    private TextInputEditText etTime;
    private TextInputEditText etNote;
    private Spinner spType;
    private Spinner spRepeat;
    private View vaccineSection;
    private ChipGroup cgVaccines;
    private TextView tvPetName;
    private MaterialButton btnSave;
    private MaterialButton btnBack;
    private MaterialButton btnDelete;
    private ProgressBar pbLoading;

    private EventController eventController;
    private PetController petController;
    private long eventId;
    private long petId;
    private Pet pet;
    private String date;
    private int hour = DEFAULT_HOUR;
    private int minute;
    private boolean done;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_event_form, true);

        eventController = new EventController(this);
        petController = new PetController(this);
        eventId = getIntent().getLongExtra(EXTRA_EVENT_ID, 0);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);

        bindViews();
        setupListeners();

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText(eventId == 0 ? R.string.event_add : R.string.event_edit);
        btnDelete.setVisibility(eventId == 0 ? View.GONE : View.VISIBLE);

        spType.setAdapter(Forms.spinnerAdapter(this, EventType.values()));
        spRepeat.setAdapter(Forms.spinnerAdapter(this, RepeatType.values()));

        setupForm(btnSave, pbLoading, tilEventTitle, tilDate);

        if (savedInstanceState != null) {
            petId = savedInstanceState.getLong(STATE_PET_ID);
            done = savedInstanceState.getBoolean(STATE_DONE);
            setDate(savedInstanceState.getString(STATE_DATE));
            setTime(savedInstanceState.getInt(STATE_HOUR), savedInstanceState.getInt(STATE_MINUTE));
            petController.getPet(petId, this::showPet);
        } else if (eventId != 0) {
            eventController.getEvent(eventId, this::fill);
        } else {
            setTime(hour, minute);
            petController.getPet(petId, this::showPet);
        }
    }

    private void bindViews() {
        tilEventTitle = findViewById(R.id.tilEventTitle);
        tilDate = findViewById(R.id.tilDate);
        tilTime = findViewById(R.id.tilTime);
        etEventTitle = findViewById(R.id.etEventTitle);
        etDate = findViewById(R.id.etDate);
        etTime = findViewById(R.id.etTime);
        etNote = findViewById(R.id.etNote);
        spType = findViewById(R.id.spType);
        spRepeat = findViewById(R.id.spRepeat);
        vaccineSection = findViewById(R.id.vaccineSection);
        cgVaccines = findViewById(R.id.cgVaccines);
        tvPetName = findViewById(R.id.tvPetName);
        btnSave = findViewById(R.id.btnSave);
        btnBack = findViewById(R.id.btnBack);
        btnDelete = findViewById(R.id.btnDelete);
        pbLoading = findViewById(R.id.pbLoading);
    }

    private void setupListeners() {
        spType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showVaccines();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        btnBack.setOnClickListener(e -> finish());
        btnSave.setOnClickListener(e -> save());
        btnDelete.setOnClickListener(e -> confirmDelete());
        etDate.setOnClickListener(e -> pickDate());
        tilDate.setEndIconOnClickListener(e -> pickDate());
        etTime.setOnClickListener(e -> pickTime());
        tilTime.setEndIconOnClickListener(e -> pickTime());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_PET_ID, petId);
        outState.putBoolean(STATE_DONE, done);
        outState.putString(STATE_DATE, date);
        outState.putInt(STATE_HOUR, hour);
        outState.putInt(STATE_MINUTE, minute);
    }

    private void fill(Event event) {
        if (!isScreenAlive())
            return;
        if (event == null) {
            finish();
            return;
        }
        petId = event.getPetId();
        done = event.isDone();
        spType.setSelection(event.getType().ordinal());
        etEventTitle.setText(event.getTitle());
        LocalDateTime time = Dates.toLocal(event.getDateTime());
        setDate(time.toLocalDate().toString());
        setTime(time.getHour(), time.getMinute());
        spRepeat.setSelection(event.getRepeatType().ordinal());
        etNote.setText(event.getNote());
        petController.getPet(petId, this::showPet);
    }

    private void showPet(Pet loaded) {
        if (!isScreenAlive())
            return;
        if (loaded == null) {
            finish();
            return;
        }
        pet = loaded;
        tvPetName.setText(pet.getName());
        showVaccines();
    }

    // COMMON VACCINES
    private void showVaccines() {
        boolean vaccine = spType.getSelectedItemPosition() == EventType.VACCINE.ordinal();
        if (pet == null || !vaccine || pet.getSpecies().getVaccinesRes() == 0) {
            vaccineSection.setVisibility(View.GONE);
            return;
        }
        cgVaccines.removeAllViews();
        for (String name : getResources().getStringArray(pet.getSpecies().getVaccinesRes())) {
            Chip chip = new Chip(this);
            chip.setText(name);
            chip.setOnClickListener(e -> etEventTitle.setText(name));
            cgVaccines.addView(chip);
        }
        vaccineSection.setVisibility(View.VISIBLE);
    }

    // DATE AND TIME
    private void pickDate() {
        LocalDate initial = date != null ? LocalDate.parse(date) : LocalDate.now();

        new DatePickerDialog(this,
                (view, year, month, day) -> setDate(Dates.toIso(year, month + 1, day)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    private void pickTime() {
        new TimePickerDialog(this, (view, pickedHour, pickedMinute) -> setTime(pickedHour, pickedMinute),
                hour, minute, true).show();
    }

    private void setDate(String isoDate) {
        date = isoDate;
        etDate.setText(isoDate == null ? "" : Dates.format(this, isoDate));
    }

    private void setTime(int hour, int minute) {
        this.hour = hour;
        this.minute = minute;
        etTime.setText(Dates.formatTime(hour, minute));
    }

    // SAVE
    private void save() {
        String title = Forms.text(etEventTitle);

        boolean valid = Forms.showError(tilEventTitle, Validators.validateEventTitle(title))
                & Forms.showError(tilDate, Validators.validateEventDate(date));
        if (!valid)
            return;

        Event event = new Event(eventId, petId, EventType.values()[spType.getSelectedItemPosition()], title,
                Dates.toMillis(date, hour, minute), Forms.text(etNote), done,
                RepeatType.values()[spRepeat.getSelectedItemPosition()], 0);

        Forms.hideKeyboard(btnSave);
        setLoading(true);
        eventController.saveEvent(event, () -> {
            if (!isScreenAlive())
                return;
            Toast.makeText(this, R.string.event_saved, Toast.LENGTH_SHORT).show();
            finish();
        }, this::showError);
    }

    // DELETE
    private void confirmDelete() {
        AppDialog.confirm(this, R.drawable.ic_delete, R.string.event_delete_title, R.string.event_delete_message,
                R.string.btn_delete, this::delete);
    }

    private void delete() {
        setLoading(true);
        eventController.deleteEvent(eventId, () -> {
            if (!isScreenAlive())
                return;
            Toast.makeText(this, R.string.event_deleted, Toast.LENGTH_SHORT).show();
            finish();
        }, this::showError);
    }

    @Override
    protected void setLoading(boolean loading) {
        super.setLoading(loading);
        btnDelete.setEnabled(!loading);
    }
}
