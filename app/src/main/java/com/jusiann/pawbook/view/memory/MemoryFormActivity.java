package com.jusiann.pawbook.view.memory;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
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
import com.jusiann.pawbook.controller.MemoryController;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Photos;
import com.jusiann.pawbook.util.Validators;
import com.jusiann.pawbook.view.common.FormActivity;

import java.io.File;

public class MemoryFormActivity extends FormActivity {
    private static final String EXTRA_PET_ID = "petId";
    private static final String STATE_PHOTO = "photo";
    private static final String STATE_PENDING = "pending";

    public static Intent newIntent(Context context, long petId) {
        return new Intent(context, MemoryFormActivity.class).putExtra(EXTRA_PET_ID, petId);
    }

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

    private MemoryController memoryController;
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
                    memoryController.importPhoto(uri, this::setPhoto, this::showError);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_memory_form, true);

        memoryController = new MemoryController(this);
        petId = getIntent().getLongExtra(EXTRA_PET_ID, 0);

        bindViews();
        setupListeners();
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

    private void bindViews() {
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
    }

    private void setupListeners() {
        btnBack.setOnClickListener(e -> finish());
        btnSave.setOnClickListener(e -> save());
        btnCamera.setOnClickListener(e -> openCamera());
        btnGallery.setOnClickListener(e -> galleryLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        ivPhoto.setOnClickListener(e -> openCamera());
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
        pendingCameraFile = Photos.newFile(this);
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
        boolean valid = Forms.showError(tilNote, Validators.validateMemoryNote(note)) & photo != null;
        if (!valid)
            return;

        Forms.hideKeyboard(btnSave);
        setLoading(true);
        memoryController.addMemory(petId, photo, note, () -> {
            saved = true;
            if (!isScreenAlive())
                return;
            Toast.makeText(this, R.string.memory_saved, Toast.LENGTH_SHORT).show();
            finish();
        }, messageRes -> {
            setLoading(false);
            showError(messageRes);
        });
    }
}
