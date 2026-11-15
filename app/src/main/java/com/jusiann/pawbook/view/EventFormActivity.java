package com.jusiann.pawbook.view;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Olay ekleme ve düzenleme formu.
 * Yeni olayda EXTRA_PET_ID (olayın ekleneceği hayvan), düzenlemede EXTRA_EVENT_ID verilir.
 */
public class EventFormActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "petId";
    public static final String EXTRA_EVENT_ID = "eventId";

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
    // 0 ise yeni olay
    private long eventId;
    private long petId;
    // Hazır aşı listesi hayvanın türüne göre gelir, hayvan yüklenene kadar null
    private Pet pet;
    // yyyy-MM-dd, seçilmediyse null. Alanda yerelleştirilmiş hali görünür, asıl değer burada tutulur
    private String date;
    private int hour = DEFAULT_HOUR;
    private int minute;
    // Düzenlenen olay tamamlanmışsa kaydedince de öyle kalır
    private boolean done;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_event_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        eventController = new EventController(this);
        petController = new PetController(this);
        eventId = getIntent().getLongExtra(EXTRA_EVENT_ID, 0);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);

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

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText(eventId == 0 ? R.string.event_add : R.string.event_edit);
        btnDelete.setVisibility(eventId == 0 ? View.GONE : View.VISIBLE);

        // SPINNER'LAR: seçenekler enum sırasıyla eklenir, seçilen sıra enum değerine karşılık gelir
        EventType[] types = EventType.values();
        String[] typeLabels = new String[types.length];
        for (int i = 0; i < types.length; i++)
            typeLabels[i] = getString(types[i].getLabelRes());
        spType.setAdapter(new ArrayAdapter<>(this, R.layout.item_spinner, typeLabels));

        RepeatType[] repeats = RepeatType.values();
        String[] repeatLabels = new String[repeats.length];
        for (int i = 0; i < repeats.length; i++)
            repeatLabels[i] = getString(repeats[i].getLabelRes());
        spRepeat.setAdapter(new ArrayAdapter<>(this, R.layout.item_spinner, repeatLabels));

        spType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showVaccines();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        Forms.clearErrorOnInput(tilEventTitle, tilDate);
        btnBack.setOnClickListener(e -> finish());
        btnSave.setOnClickListener(e -> save());
        btnDelete.setOnClickListener(e -> confirmDelete());
        etDate.setOnClickListener(e -> pickDate());
        tilDate.setEndIconOnClickListener(e -> pickDate());
        etTime.setOnClickListener(e -> pickTime());
        tilTime.setEndIconOnClickListener(e -> pickTime());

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

    // Ekran döndürülünce yazı alanları ve Spinner'lar kendiliğinden korunur, seçilen tarih ve saat ayrıca kaydedilir
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_PET_ID, petId);
        outState.putBoolean(STATE_DONE, done);
        outState.putString(STATE_DATE, date);
        outState.putInt(STATE_HOUR, hour);
        outState.putInt(STATE_MINUTE, minute);
    }

    // DÜZENLEME: alanları mevcut olayla doldur
    private void fill(Event event) {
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
        if (loaded == null) {
            finish();
            return;
        }
        pet = loaded;
        tvPetName.setText(pet.getName());
        showVaccines();
    }

    // HAZIR AŞILAR
    /** Tür "Aşı" ise hayvanın türüne uygun aşılar gösterilir; birine dokununca başlığa yazılır. */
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

    // TARİH VE SAAT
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

    // KAYDET
    private void save() {
        String title = Forms.text(etEventTitle);

        boolean valid = Forms.showError(tilEventTitle, Validators.validateEventTitle(title))
                & Forms.showError(tilDate, Validators.validateEventDate(date));
        if (!valid)
            return;

        // created_at'i sunucu doldurur, bu yüzden 0 gönderilir
        Event event = new Event(eventId, petId, EventType.values()[spType.getSelectedItemPosition()], title,
                Dates.toMillis(date, hour, minute), Forms.text(etNote), done,
                RepeatType.values()[spRepeat.getSelectedItemPosition()], 0);

        Forms.hideKeyboard(btnSave);
        setLoading(true);
        eventController.saveEvent(event, () -> {
            Toast.makeText(this, R.string.event_saved, Toast.LENGTH_SHORT).show();
            finish();
        }, this::showError);
    }

    // SİLME
    private void confirmDelete() {
        AppDialog.confirm(this, R.drawable.ic_delete, R.string.event_delete_title, R.string.event_delete_message,
                R.string.btn_delete, this::delete);
    }

    private void delete() {
        setLoading(true);
        eventController.deleteEvent(eventId, () -> {
            Toast.makeText(this, R.string.event_deleted, Toast.LENGTH_SHORT).show();
            finish();
        }, this::showError);
    }

    private void showError(int messageRes) {
        setLoading(false);
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        btnSave.setEnabled(!loading);
        btnDelete.setEnabled(!loading);
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
