package com.jusiann.pawbook.view.pet;

import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.view.BaseActivity;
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
            AppToast.show(this, R.drawable.ic_person, R.string.widget_signed_out);
            finish();
            return;
        }
        setScreen(R.layout.activity_widget_config, false);

        tvEmpty = findViewById(R.id.tvEmpty);
        rvPets = findViewById(R.id.rvPets);

        adapter = new PetAdapter(this::choose);
        adapter.setGrid(false);
        rvPets.setLayoutManager(new LinearLayoutManager(this));
        rvPets.setAdapter(adapter);

        new PetController(this).loadPets(this::showPets, this::showLoadError);
    }

    // DATA
    private void showPets(List<Pet> pets) {
        adapter.setPets(pets);
        tvEmpty.setVisibility(pets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // SAVE
    private void choose(Pet pet) {
        new AppSettings(this).setWidgetPetId(widgetId, pet.id);

        new Thread(() -> {
            PetWidgetProvider.render(this, AppWidgetManager.getInstance(this), widgetId);

            runOnUiThread(() -> {
                setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
                finish();
            });
        }).start();
    }
}
