package com.jusiann.pawbook.view.pet;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.jusiann.pawbook.R;

import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.BaseActivity;

import java.util.ArrayList;
import java.util.List;

public class MemoriesActivity extends BaseActivity {
    private TextView tvPetName;
    private TextView tvEmpty;
    private RecyclerView rvMemories;
    private MaterialButton btnBack;
    private FloatingActionButton fabAdd;

    private PetController petController;
    private MemoryMonthAdapter adapter;
    private List<Memory> memories = new ArrayList<>();
    private long petId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_memories, false);

        petController = new PetController(this);
        petId = getIntent().getLongExtra("petId", 0);

        tvPetName = findViewById(R.id.tvPetName);
        tvEmpty = findViewById(R.id.tvEmpty);
        rvMemories = findViewById(R.id.rvMemories);
        btnBack = findViewById(R.id.btnBack);
        fabAdd = findViewById(R.id.fabAdd);

        btnBack.setOnClickListener(e -> finish());
        fabAdd.setOnClickListener(e -> startActivity(new Intent(this, MemoryFormActivity.class).putExtra("petId", petId)));

        adapter = new MemoryMonthAdapter(getResources().getInteger(R.integer.memory_columns), this::openDay,
                this::delete);
        rvMemories.setLayoutManager(new LinearLayoutManager(this));
        rvMemories.setAdapter(adapter);
        petController.getPet(petId, this::showPet);
        Animations.revealOnce(this, rvMemories, findViewById(R.id.tvTitle), tvPetName, rvMemories);
    }

    @Override
    protected void onResume() {
        super.onResume();
        petController.loadMemories(petId, this::showMemories);
    }

    @Override
    protected View snackbarAnchor() {
        return fabAdd;
    }

    // DATA
    private void showPet(Pet pet) {
        if (!isScreenAlive())
            return;
        if (pet == null) {
            finish();
            return;
        }
        tvPetName.setText(pet.name);
    }

    private void showMemories(List<Memory> loaded) {
        if (!isScreenAlive())
            return;
        memories = new ArrayList<>(loaded);
        render();
    }

    private void render() {
        adapter.setMemories(memories);
        tvEmpty.setVisibility(memories.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // PAGER
    private void openDay(List<Memory> day) {
        MemoryViewer.show(this, day, this::delete);
    }

    // DELETE
    private void delete(Memory memory) {
        int index = memories.indexOf(memory);
        if (index < 0)
            return;
        memories.remove(index);
        render();
        showUndo(R.string.memory_deleted, () -> {
            memories.add(Math.min(index, memories.size()), memory);
            render();
        }, () -> petController.deleteMemory(memory, () -> {
        }, messageRes -> {
            showError(messageRes);
            petController.loadMemories(petId, this::showMemories);
        }));
    }
}
