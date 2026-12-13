package com.jusiann.pawbook.view.pet;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.PetPhotos;
import com.jusiann.pawbook.util.Photos;
import com.jusiann.pawbook.util.Validators;
import com.jusiann.pawbook.view.common.FormActivity;
import com.jusiann.pawbook.view.common.PetAvatar;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;

public class PetFormActivity extends FormActivity {
    private static final String EXTRA_PET_ID = "petId";

    public static Intent newIntent(Context context) {
        return new Intent(context, PetFormActivity.class);
    }

    public static Intent editIntent(Context context, long petId) {
        return newIntent(context).putExtra(EXTRA_PET_ID, petId);
    }

    private static final String STATE_BIRTH_DATE = "birthDate";
    private static final String STATE_SPECIES = "species";
    private static final String STATE_PHOTO = "photo";
    private static final String STATE_PENDING = "pending";
    private static final String STATE_REMOVE = "removePhoto";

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
    private ImageView ivPetPhoto;
    private MaterialButton btnPhotoCamera;
    private MaterialButton btnPhotoGallery;
    private MaterialButton btnPhotoRemove;

    private PetController petController;
    private long petId;
    private String birthDate;
    private Species species = Species.DOG;
    private boolean petHasPhoto;
    private File newPhoto;
    private boolean removePhoto;
    private File pendingCameraFile;
    private boolean saved;

    private final ActivityResultLauncher<Uri> cameraLauncher =

            registerForActivityResult(new ActivityResultContracts.TakePicture(), taken -> {
                if (taken)
                    setNewPhoto(pendingCameraFile);
                else if (pendingCameraFile != null)
                    pendingCameraFile.delete();
                pendingCameraFile = null;
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher =

            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null)
                    importGalleryPhoto(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_pet_form, true);

        petController = new PetController(this);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);
        petHasPhoto = petId != 0 && PetPhotos.exists(this, petId);

        bindViews();
        setupListeners();

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText(petId == 0 ? R.string.pet_add : R.string.pet_edit);

        buildSpeciesOptions();

        setupForm(btnSave, pbLoading, tilName, tilBirthDate, tilWeight);

        if (savedInstanceState != null) {
            setBirthDate(savedInstanceState.getString(STATE_BIRTH_DATE));
            selectSpecies(Species.valueOf(savedInstanceState.getString(STATE_SPECIES)));
            String photo = savedInstanceState.getString(STATE_PHOTO);
            if (photo != null)
                newPhoto = new File(photo);
            String pending = savedInstanceState.getString(STATE_PENDING);
            if (pending != null)
                pendingCameraFile = new File(pending);
            removePhoto = savedInstanceState.getBoolean(STATE_REMOVE);
        } else if (petId != 0)
            petController.getPet(petId, this::fill);
        renderPhoto();
    }

    private void bindViews() {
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
        ivPetPhoto = findViewById(R.id.ivPetPhoto);
        btnPhotoCamera = findViewById(R.id.btnPhotoCamera);
        btnPhotoGallery = findViewById(R.id.btnPhotoGallery);
        btnPhotoRemove = findViewById(R.id.btnPhotoRemove);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(e -> finish());
        btnSave.setOnClickListener(e -> save());
        etBirthDate.setOnClickListener(e -> pickBirthDate());
        tilBirthDate.setEndIconOnClickListener(e -> pickBirthDate());
        btnPhotoCamera.setOnClickListener(e -> openCamera());
        btnPhotoGallery.setOnClickListener(e -> galleryLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        btnPhotoRemove.setOnClickListener(e -> clearPhoto());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_BIRTH_DATE, birthDate);
        outState.putString(STATE_SPECIES, species.name());
        outState.putString(STATE_PHOTO, newPhoto == null ? null : newPhoto.getAbsolutePath());
        outState.putString(STATE_PENDING, pendingCameraFile == null ? null : pendingCameraFile.getAbsolutePath());
        outState.putBoolean(STATE_REMOVE, removePhoto);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing() && newPhoto != null && !saved)
            newPhoto.delete();
    }

    private void fill(Pet pet) {
        if (!isScreenAlive())
            return;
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

    // SPECIES CARDS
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
        renderPhoto();
    }

    // PHOTO
    private void openCamera() {
        pendingCameraFile = PetPhotos.newTempFile(this);
        cameraLauncher.launch(Photos.uriFor(this, pendingCameraFile));
    }

    private void importGalleryPhoto(Uri uri) {
        new Thread(() -> {
            try {
                File copy = PetPhotos.importFrom(this, uri);
                runOnUiThread(() -> setNewPhoto(copy));
            } catch (IOException e) {
                runOnUiThread(() -> showError(R.string.err_unknown));
            }
        }).start();
    }

    private void setNewPhoto(File file) {
        if (!isScreenAlive())
            return;
        if (newPhoto != null)
            newPhoto.delete();
        newPhoto = file;
        removePhoto = false;
        renderPhoto();
    }

    private void clearPhoto() {
        if (newPhoto != null) {
            newPhoto.delete();
            newPhoto = null;
        }
        removePhoto = petHasPhoto;
        renderPhoto();
    }

    private boolean hasPhoto() {
        return newPhoto != null || (petHasPhoto && !removePhoto);
    }

    private void renderPhoto() {
        if (newPhoto != null)
            PetAvatar.showPhoto(ivPetPhoto, newPhoto);
        else if (petHasPhoto && !removePhoto)
            PetAvatar.showPhoto(ivPetPhoto, PetPhotos.file(this, petId));
        else
            PetAvatar.showSpecies(ivPetPhoto, species);
        btnPhotoRemove.setVisibility(hasPhoto() ? View.VISIBLE : View.GONE);
    }

    // BIRTH DATE
    private void pickBirthDate() {
        LocalDate initial = birthDate != null ? LocalDate.parse(birthDate) : LocalDate.now();
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, day) -> setBirthDate(Dates.toIso(year, month + 1, day)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void setBirthDate(String isoDate) {
        birthDate = isoDate;
        etBirthDate.setText(isoDate == null ? "" : Dates.format(this, isoDate));
    }

    // SAVE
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
        petController.savePet(pet, newPhoto, removePhoto && newPhoto == null, savedPet -> {
            saved = true;
            if (!isScreenAlive())
                return;
            Toast.makeText(this, R.string.pet_saved, Toast.LENGTH_SHORT).show();
            finish();
        }, this::showError);
    }
}
