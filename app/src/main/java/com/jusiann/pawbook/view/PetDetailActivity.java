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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;


/**
 * Hayvan detayı: bilgiler, not, düzenleme ve silme. Hayvanın id'si Intent ile gelir (EXTRA_PET_ID).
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
    private MaterialButton btnBack;
    private MaterialButton btnEdit;
    private MaterialButton btnDelete;

    private PetController petController;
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
        btnBack = findViewById(R.id.btnBack);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);

        btnBack.setOnClickListener(e -> finish());
        btnEdit.setOnClickListener(e -> openForm());
        btnDelete.setOnClickListener(e -> confirmDelete());
    }

    // Düzenlemeden dönünce bilgiler yenilensin diye her onResume'da okunur
    @Override
    protected void onResume() {
        super.onResume();
        petController.getPet(petId, this::showPet);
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
            Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
        });
    }
}
