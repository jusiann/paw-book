package com.jusiann.pawbook.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.EventStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Takvim. Ay görünümünde olayı olan günler noktayla işaretlenir ve seçilen günün olayları listelenir;
 * liste görünümünde tüm hayvanların tüm olayları alt alta görünür.
 */
public class CalendarActivity extends AppCompatActivity {

    private static final String STATE_MONTH = "month";
    private static final String STATE_SELECTED = "selected";
    private static final String STATE_LIST_MODE = "listMode";

    private static final int DAYS_IN_WEEK = 7;
    // Aynı günde birden çok olay varsa nokta en acil olanın rengini alır (soldan sağa öncelik)
    private static final int[] DOT_PRIORITY = {R.color.status_bad, R.color.status_warn, R.color.accent, R.color.ink_hint};

    private View monthSection;
    private TextView tvMonth;
    private TextView tvEmpty;
    private LinearLayout weekdayRow;
    private RecyclerView rvDays;
    private RecyclerView rvEvents;
    private MaterialButton btnToggleView;
    private MaterialButton btnPrevMonth;
    private MaterialButton btnNextMonth;

    private EventController eventController;
    private PetController petController;
    private CalendarDayAdapter dayAdapter;
    private EventAdapter eventAdapter;

    private List<Event> events = new ArrayList<>();
    private YearMonth month = YearMonth.now();
    private LocalDate selected = LocalDate.now();
    private boolean listMode;
    private Locale locale;
    private DayOfWeek firstDayOfWeek;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_calendar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            // Alt boşluk burada verildi, alt menü ayrıca eklemesin
            return WindowInsetsCompat.CONSUMED;
        });

        eventController = new EventController(this);
        petController = new PetController(this);
        locale = getResources().getConfiguration().getLocales().get(0);
        firstDayOfWeek = WeekFields.of(locale).getFirstDayOfWeek();

        monthSection = findViewById(R.id.monthSection);
        tvMonth = findViewById(R.id.tvMonth);
        tvEmpty = findViewById(R.id.tvEmpty);
        weekdayRow = findViewById(R.id.weekdayRow);
        rvDays = findViewById(R.id.rvDays);
        rvEvents = findViewById(R.id.rvEvents);
        btnToggleView = findViewById(R.id.btnToggleView);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);

        if (savedInstanceState != null) {
            month = YearMonth.parse(savedInstanceState.getString(STATE_MONTH));
            selected = LocalDate.parse(savedInstanceState.getString(STATE_SELECTED));
            listMode = savedInstanceState.getBoolean(STATE_LIST_MODE);
        }

        dayAdapter = new CalendarDayAdapter(this::selectDay);
        rvDays.setLayoutManager(new GridLayoutManager(this, DAYS_IN_WEEK));
        rvDays.setAdapter(dayAdapter);

        eventAdapter = new EventAdapter(this::openEventForm, this::completeEvent);
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(eventAdapter);

        buildWeekdayRow();
        btnPrevMonth.setOnClickListener(e -> showMonth(month.minusMonths(1)));
        btnNextMonth.setOnClickListener(e -> showMonth(month.plusMonths(1)));
        btnToggleView.setOnClickListener(e -> {
            listMode = !listMode;
            render();
        });
        BottomNav.setup(this, R.id.nav_calendar);
    }

    // Olay formundan dönünce liste yenilensin diye her onResume'da yüklenir
    @Override
    protected void onResume() {
        super.onResume();
        loadEvents();
        petController.loadPets(this::showPetNames, messageRes -> {
            // Bağlantı hatası olayların yüklenmesinde zaten gösterilir
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_MONTH, month.toString());
        outState.putString(STATE_SELECTED, selected.toString());
        outState.putBoolean(STATE_LIST_MODE, listMode);
    }

    // VERİ
    private void loadEvents() {
        eventController.loadEvents(loaded -> {
            events = loaded;
            render();
        }, this::showError);
    }

    private void showPetNames(List<Pet> pets) {
        Map<Long, String> names = new HashMap<>();
        for (Pet pet : pets)
            names.put(pet.getId(), pet.getName());
        eventAdapter.setPetNames(names);
    }

    // GÖRÜNÜM
    /** Seçili görünüme göre ekranı çizer: ayda seçilen günün, listede tüm olayların listesi. */
    private void render() {
        monthSection.setVisibility(listMode ? View.GONE : View.VISIBLE);
        // Butonda geçilecek görünümün simgesi durur
        btnToggleView.setIconResource(listMode ? R.drawable.ic_calendar : R.drawable.ic_list);

        List<Event> visible = events;
        if (!listMode) {
            renderMonth();
            visible = new ArrayList<>();
            for (Event event : events)
                if (dayOf(event).equals(selected))
                    visible.add(event);
        }
        eventAdapter.setEvents(EventStatus.pendingFirst(visible));
        tvEmpty.setText(listMode ? R.string.calendar_empty : R.string.calendar_day_empty);
        tvEmpty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void renderMonth() {
        // "kasım 2026" → "Kasım 2026"
        String title = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale));
        title = title.substring(0, 1).toUpperCase(locale) + title.substring(1);
        tvMonth.setText(title);

        // Ayın ilk günü haftanın kaçıncı günüyse o kadar boş hücre bırakılır
        List<LocalDate> days = new ArrayList<>();
        int blanks = (month.atDay(1).getDayOfWeek().getValue() - firstDayOfWeek.getValue() + DAYS_IN_WEEK) % DAYS_IN_WEEK;
        for (int i = 0; i < blanks; i++)
            days.add(null);
        for (int day = 1; day <= month.lengthOfMonth(); day++)
            days.add(month.atDay(day));

        dayAdapter.setMonth(days, dotColors(), selected);
    }

    /** Olayı olan her gün için noktanın rengi: o günün en acil olayının rengi. */
    private Map<LocalDate, Integer> dotColors() {
        Map<LocalDate, Integer> colors = new HashMap<>();
        for (Event event : events) {
            LocalDate day = dayOf(event);
            int colorRes = EventStatus.colorRes(event);
            Integer current = colors.get(day);
            if (current == null || priority(colorRes) < priority(current))
                colors.put(day, colorRes);
        }
        return colors;
    }

    private static int priority(int colorRes) {
        for (int i = 0; i < DOT_PRIORITY.length; i++)
            if (DOT_PRIORITY[i] == colorRes)
                return i;
        return DOT_PRIORITY.length;
    }

    private static LocalDate dayOf(Event event) {
        return Dates.toLocal(event.getDateTime()).toLocalDate();
    }

    /** Gün adlarını (Pzt, Sal...) haftanın ilk gününden başlayarak yazar. */
    private void buildWeekdayRow() {
        for (int i = 0; i < DAYS_IN_WEEK; i++) {
            TextView label = new TextView(this);
            label.setText(firstDayOfWeek.plus(i).getDisplayName(TextStyle.SHORT, locale));
            label.setTextAppearance(R.style.TextAppearance_PawBook_Caption);
            label.setGravity(Gravity.CENTER);
            weekdayRow.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
    }

    private void showMonth(YearMonth newMonth) {
        month = newMonth;
        render();
    }

    private void selectDay(LocalDate day) {
        selected = day;
        render();
    }

    // OLAY İŞLEMLERİ
    private void openEventForm(Event event) {
        Intent intent = new Intent(this, EventFormActivity.class);
        intent.putExtra(EventFormActivity.EXTRA_EVENT_ID, event.getId());
        startActivity(intent);
    }

    private void completeEvent(Event event) {
        eventController.completeEvent(event, () -> {
            boolean repeats = event.getRepeatType() != RepeatType.NONE;
            Toast.makeText(this, repeats ? R.string.event_completed_repeat : R.string.event_completed,
                    Toast.LENGTH_SHORT).show();
            loadEvents();
        }, this::showError);
    }

    private void showError(int messageRes) {
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }
}
