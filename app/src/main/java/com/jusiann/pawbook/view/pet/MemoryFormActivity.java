package com.jusiann.pawbook.view.pet;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Photos;
import com.jusiann.pawbook.view.FormActivity;

import java.io.File;

public class MemoryFormActivity extends FormActivity {
    private static final String STATE_PHOTO = "photo";
    private static final String STATE_PENDING = "pending";

    private ImageView ivPhoto;
    private View photoHint;
    private TextView tvPhotoError;
    private TextInputLayout tilNote;
    private TextInputEditText etNote;
    private MaterialButton btnCamera;
    private MaterialButton btnGallery;
    private MaterialButton btnSave;
    private MaterialButton btnBack;
    private ProgressBar pbLoading;

    private PetController petController;
    private long petId;
    private File photo;
    private File pendingCameraFile;
    private boolean saved;

    private final ActivityResultLauncher<Uri> cameraLauncher =

            registerForActivityResult(new ActivityResultContracts.TakePicture(), taken -> {
                if (taken)
                    setPhoto(pendingCameraFile);
                else if (pendingCameraFile != null)
                    pendingCameraFile.delete();
                pendingCameraFile = null;
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher =

            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null)
                    petController.importMemoryPhoto(uri, this::setPhoto, this::showError);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_memory_form, true);

        petController = new PetController(this);
        petId = getIntent().getLongExtra("petId", 0);

        ivPhoto = findViewById(R.id.ivPhoto);
        photoHint = findViewById(R.id.photoHint);
        tvPhotoError = findViewById(R.id.tvPhotoError);
        tilNote = findViewById(R.id.tilNote);
        etNote = findViewById(R.id.etNote);
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);
        btnSave = findViewById(R.id.btnSave);
        btnBack = findViewById(R.id.btnBack);
        pbLoading = findViewById(R.id.pbLoading);

        btnBack.setOnClickListener(e -> finish());
        btnSave.setOnClickListener(e -> save());
        btnCamera.setOnClickListener(e -> openCamera());
        btnGallery.setOnClickListener(e -> galleryLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        ivPhoto.setOnClickListener(e -> openCamera());
        setupForm(btnSave, pbLoading, tilNote);

        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_PHOTO);
            if (saved != null)
                setPhoto(new File(saved));
            String pending = savedInstanceState.getString(STATE_PENDING);
            if (pending != null)
                pendingCameraFile = new File(pending);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PHOTO, photo == null ? null : photo.getAbsolutePath());
        outState.putString(STATE_PENDING, pendingCameraFile == null ? null : pendingCameraFile.getAbsolutePath());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing() && photo != null && !saved)
            photo.delete();
    }

    // PHOTO
    private void openCamera() {
        pendingCameraFile = Photos.newMemoryFile(this);
        cameraLauncher.launch(Photos.uriFor(this, pendingCameraFile));
    }

    private void setPhoto(File file) {
        if (!isScreenAlive())
            return;
        if (photo != null && !photo.equals(file))
            photo.delete();
        photo = file;
        photoHint.setVisibility(View.GONE);
        tvPhotoError.setVisibility(View.GONE);
        Photos.loadInto(ivPhoto, file.getAbsolutePath(), getResources().getDimensionPixelSize(R.dimen.memory_card));
    }

    // SAVE
    private void save() {
        String note = Forms.text(etNote);
        tvPhotoError.setVisibility(photo == null ? View.VISIBLE : View.GONE);
        boolean valid = Forms.showError(tilNote, note.isEmpty() ? R.string.err_memory_note_empty : null) & photo != null;
        if (!valid)
            return;

        Forms.hideKeyboard(btnSave);
        setLoading(true);
        petController.addMemory(petId, photo, note, () -> {
            saved = true;
            if (!isScreenAlive())
                return;
            AppToast.show(this, R.string.memory_saved);
            finish();
        }, messageRes -> {
            setLoading(false);
            showError(messageRes);
        });
    }
}
