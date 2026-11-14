package com.jusiann.pawbook.view;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Validators;

import java.time.LocalDate;

/**
 * Hayvan ekleme ve düzenleme formu. EXTRA_PET_ID verilirse o hayvan düzenlenir, verilmezse yeni hayvan eklenir.
 */
public class PetFormActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "petId";

    private static final String STATE_BIRTH_DATE = "birthDate";
    private static final String STATE_SPECIES = "species";

    private TextInputLayout tilName;
    private TextInputLayout tilBirthDate;
    private TextInputLayout tilWeight;
    private TextInputEditText etName;
    private TextInputEditText etBreed;
    private TextInputEditText etBirthDate;
    private TextInputEditText etWeight;
    private TextInputEditText etNote;
    private LinearLayout speciesOptions;
    private MaterialButton btnSave;
    private MaterialButton btnBack;
    private ProgressBar pbLoading;

    private PetController petController;
    // 0 ise yeni hayvan
    private long petId;
    // yyyy-MM-dd, seçilmediyse null. Alanda yerelleştirilmiş hali görünür, asıl değer burada tutulur
    private String birthDate;
    private Species species = Species.DOG;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pet_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        petController = new PetController(this);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);

        tilName = findViewById(R.id.tilName);
        tilBirthDate = findViewById(R.id.tilBirthDate);
        tilWeight = findViewById(R.id.tilWeight);
        etName = findViewById(R.id.etName);
        etBreed = findViewById(R.id.etBreed);
        etBirthDate = findViewById(R.id.etBirthDate);
        etWeight = findViewById(R.id.etWeight);
        etNote = findViewById(R.id.etNote);
        speciesOptions = findViewById(R.id.speciesOptions);
        btnSave = findViewById(R.id.btnSave);
        btnBack = findViewById(R.id.btnBack);
        pbLoading = findViewById(R.id.pbLoading);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText(petId == 0 ? R.string.pet_add : R.string.pet_edit);

        buildSpeciesOptions();

        // Doğum tarihi alanı da metin değişince (tarih seçilince) hatasını temizler
        Forms.clearErrorOnInput(tilName, tilBirthDate, tilWeight);
        btnBack.setOnClickListener(e -> finish());
        btnSave.setOnClickListener(e -> save());
        etBirthDate.setOnClickListener(e -> pickBirthDate());
        tilBirthDate.setEndIconOnClickListener(e -> pickBirthDate());

        if (savedInstanceState != null) {
            setBirthDate(savedInstanceState.getString(STATE_BIRTH_DATE));
            selectSpecies(Species.valueOf(savedInstanceState.getString(STATE_SPECIES)));
        } else if (petId != 0)
            petController.getPet(petId, this::fill);
    }

    // Ekran döndürülünce yazı alanları kendiliğinden korunur, seçilen tarih ve tür ayrıca kaydedilir
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_BIRTH_DATE, birthDate);
        outState.putString(STATE_SPECIES, species.name());
    }

    // DÜZENLEME: alanları mevcut hayvanla doldur
    private void fill(Pet pet) {
        if (pet == null) {
            finish();
            return;
        }
        etName.setText(pet.getName());
        selectSpecies(pet.getSpecies());
        etBreed.setText(pet.getBreed());
        setBirthDate(pet.getBirthDate());
        etWeight.setText(Forms.formatDecimal(pet.getWeight()));
        etNote.setText(pet.getNote());
    }

    // TÜR KARTLARI
    /** Her tür için simgeli bir kart ekler. Kartlar eşit genişlikte yan yana durur. */
    private void buildSpeciesOptions() {
        LayoutInflater inflater = LayoutInflater.from(this);
        int gap = getResources().getDimensionPixelSize(R.dimen.space_s);
        for (Species option : Species.values()) {
            View card = inflater.inflate(R.layout.item_species_option, speciesOptions, false);
            ImageView ivIcon = card.findViewById(R.id.ivSpeciesIcon);
            TextView tvName = card.findViewById(R.id.tvSpeciesName);
            ivIcon.setImageResource(option.getIconRes());
            tvName.setText(option.getLabelRes());
            if (option.ordinal() > 0)
                ((LinearLayout.LayoutParams) card.getLayoutParams()).setMarginStart(gap);
            card.setOnClickListener(e -> selectSpecies(option));
            speciesOptions.addView(card);
        }
        selectSpecies(species);
    }

    private void selectSpecies(Species selected) {
        species = selected;
        for (int i = 0; i < speciesOptions.getChildCount(); i++)
            speciesOptions.getChildAt(i).setSelected(i == selected.ordinal());
    }

    // DOĞUM TARİHİ
    private void pickBirthDate() {
        LocalDate initial = birthDate != null ? LocalDate.parse(birthDate) : LocalDate.now();
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, day) -> setBirthDate(Dates.toIso(year, month + 1, day)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
        // Gelecek tarih seçilemez
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void setBirthDate(String isoDate) {
        birthDate = isoDate;
        etBirthDate.setText(isoDate == null ? "" : Dates.format(this, isoDate));
    }

    // KAYDET
    private void save() {
        String name = Forms.text(etName);
        String weight = Forms.text(etWeight);

        boolean valid = Forms.showError(tilName, Validators.validatePetName(name))
                & Forms.showError(tilBirthDate, Validators.validateBirthDate(birthDate))
                & Forms.showError(tilWeight, Validators.validateWeight(weight));
        if (!valid)
            return;

        Pet pet = new Pet(petId, name, species,
                Forms.text(etBreed), birthDate, Forms.parseDecimal(weight), Forms.text(etNote));

        Forms.hideKeyboard(btnSave);
        setLoading(true);
        petController.savePet(pet, saved -> {
            Toast.makeText(this, R.string.pet_saved, Toast.LENGTH_SHORT).show();
            finish();
        }, this::showError);
    }

    private void showError(int messageRes) {
        setLoading(false);
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        btnSave.setEnabled(!loading);
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
