package com.jusiann.pawbook.view.pet;

import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.view.common.BaseActivity;
import com.jusiann.pawbook.widget.PetWidgetProvider;

import java.util.List;

public class PetWidgetConfigActivity extends BaseActivity {
    private TextView tvEmpty;
    private RecyclerView rvPets;

    private PetAdapter adapter;
    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }
        if (new AuthController(this).getCurrentUser() == null) {
            Toast.makeText(this, R.string.widget_signed_out, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setScreen(R.layout.activity_widget_config, false);

        bindViews();
        adapter = new PetAdapter(this::choose);
        adapter.setGrid(false);
        rvPets.setLayoutManager(new LinearLayoutManager(this));
        rvPets.setAdapter(adapter);

        new PetController(this).loadPets(this::showPets, this::showLoadError);
    }

    private void bindViews() {
        tvEmpty = findViewById(R.id.tvEmpty);
        rvPets = findViewById(R.id.rvPets);
    }

    private void showPets(List<Pet> pets) {
        adapter.setPets(pets);
        tvEmpty.setVisibility(pets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void choose(Pet pet) {
        new AppSettings(this).setWidgetPetId(widgetId, pet.getId());

        new Thread(() -> {
            PetWidgetProvider.render(this, AppWidgetManager.getInstance(this), widgetId);

            runOnUiThread(() -> {
                setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
                finish();
            });
        }).start();
    }
}
