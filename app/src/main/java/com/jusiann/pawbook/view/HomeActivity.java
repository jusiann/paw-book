package com.jusiann.pawbook.view;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Transitions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ana ekran: kullanıcının hayvanları kart (2 sütun) ya da liste olarak görünür.
 * Her kartta hayvanın en yakın bekleyen olayının geri sayımı vardır.
 * Liste her onResume'da yenilenir, böylece ekleme, düzenleme ve silmeden dönünce günceldir.
 */
public class HomeActivity extends AppCompatActivity {

    private static final String PREF_GRID = "home_grid";
    private static final int GRID_COLUMNS = 2;

    private TextView tvGreeting;
    private TextView tvPetCount;
    private RecyclerView rvPets;
    private View emptyState;
    private View emptySpace;
    private MaterialButton btnToggleView;
    private MaterialButton btnLogout;
    private MaterialButton btnAddFirst;
    private FloatingActionButton fabAdd;

    private AuthController authController;
    private PetController petController;
    private EventController eventController;
    private PetAdapter adapter;
    private GridLayoutManager layoutManager;
    private SharedPreferences prefs;
    private boolean grid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            // Alt boşluk burada verildi, alt menü ayrıca eklemesin
            return WindowInsetsCompat.CONSUMED;
        });

        authController = new AuthController(this);
        petController = new PetController(this);
        eventController = new EventController(this);
        prefs = getPreferences(MODE_PRIVATE);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvPetCount = findViewById(R.id.tvPetCount);
        rvPets = findViewById(R.id.rvPets);
        emptyState = findViewById(R.id.emptyState);
        emptySpace = findViewById(R.id.emptySpace);
        btnToggleView = findViewById(R.id.btnToggleView);
        btnLogout = findViewById(R.id.btnLogout);
        btnAddFirst = findViewById(R.id.btnAddFirst);
        fabAdd = findViewById(R.id.fabAdd);

        User user = authController.getCurrentUser();
        if (user == null) {
            openLogin();
            return;
        }
        tvGreeting.setText(getString(R.string.home_greeting, user.getDisplayName()));

        // HAYVAN LİSTESİ
        adapter = new PetAdapter(this::openDetail);
        layoutManager = new GridLayoutManager(this, GRID_COLUMNS);
        rvPets.setLayoutManager(layoutManager);
        rvPets.setAdapter(adapter);
        applyViewMode(prefs.getBoolean(PREF_GRID, true));

        btnToggleView.setOnClickListener(e -> applyViewMode(!grid));
        btnLogout.setOnClickListener(e -> confirmLogout());
        btnAddFirst.setOnClickListener(e -> openForm());
        fabAdd.setOnClickListener(e -> openForm());
        BottomNav.setup(this, R.id.nav_pets);

        if (savedInstanceState == null)
            Transitions.revealUp(tvGreeting, tvPetCount, rvPets);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter == null)
            return;
        petController.loadPets(this::showPets, this::showError);
        eventController.loadEvents(this::showNextEvents, messageRes -> {
            // Bağlantı hatası hayvanların yüklenmesinde zaten gösterilir
        });
    }

    // LİSTE
    private void showPets(List<Pet> pets) {
        adapter.setPets(pets);
        tvPetCount.setText(getResources().getQuantityString(R.plurals.home_pet_count, pets.size(), pets.size()));
        boolean empty = pets.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptySpace.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvPets.setVisibility(empty ? View.GONE : View.VISIBLE);
        fabAdd.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    /** Her hayvan için en yakın bekleyen olayı bulur. Olaylar zamana göre sıralı gelir, ilk rastlanan en yakınıdır. */
    private void showNextEvents(List<Event> events) {
        Map<Long, Event> nextEvents = new HashMap<>();
        for (Event event : events)
            if (!event.isDone())
                nextEvents.putIfAbsent(event.getPetId(), event);
        adapter.setNextEvents(nextEvents);
    }

    /** Kart görünümünde 2 sütun, liste görünümünde tek sütun. Seçim hatırlanır. */
    private void applyViewMode(boolean grid) {
        this.grid = grid;
        layoutManager.setSpanCount(grid ? GRID_COLUMNS : 1);
        adapter.setGrid(grid);
        // Butonda geçilecek görünümün simgesi durur
        btnToggleView.setIconResource(grid ? R.drawable.ic_list : R.drawable.ic_grid);
        prefs.edit().putBoolean(PREF_GRID, grid).apply();
    }

    private void showError(int messageRes) {
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    // GEZİNME
    private void openDetail(Pet pet) {
        Intent intent = new Intent(this, PetDetailActivity.class);
        intent.putExtra(PetDetailActivity.EXTRA_PET_ID, pet.getId());
        startActivity(intent);
    }

    private void openForm() {
        startActivity(new Intent(this, PetFormActivity.class));
    }

    // ÇIKIŞ
    private void confirmLogout() {
        AppDialog.confirm(this, R.drawable.ic_logout, R.string.logout_title, R.string.logout_message,
                R.string.btn_logout, this::logout);
    }

    private void logout() {
        btnLogout.setEnabled(false);
        authController.logout(() -> {
            Toast.makeText(this, R.string.logout_done, Toast.LENGTH_SHORT).show();
            openLogin();
        });
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Transitions.startWithFade(this, intent);
    }
}
