package com.jusiann.pawbook.scenario;

import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.res.Configuration;
import android.view.View;
import android.widget.DatePicker;
import android.widget.TimePicker;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.chip.Chip;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.DailyTask;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.view.MainActivity;
import com.jusiann.pawbook.view.auth.LoginActivity;
import com.jusiann.pawbook.view.calendar.CalendarFragment;
import com.jusiann.pawbook.view.calendar.EventFormActivity;
import com.jusiann.pawbook.view.pet.PetDetailActivity;
import com.jusiann.pawbook.view.pet.PetFormActivity;
import com.jusiann.pawbook.view.pet.PetsFragment;
import com.jusiann.pawbook.view.settings.SettingsFragment;
import com.jusiann.pawbook.view.today.TodayFragment;
import com.jusiann.pawbook.view.vet.VetsFragment;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

// Numaralar test-senaryolari.md ile aynıdır
@RunWith(AndroidJUnit4.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class ScenarioTest extends ScenarioSupport {
    private static final int[] TABS = {
            R.id.nav_today, R.id.nav_calendar, R.id.nav_vets, R.id.nav_settings, R.id.nav_pets};
    private static final Class<?>[] TAB_SCREENS = {
            TodayFragment.class, CalendarFragment.class, VetsFragment.class, SettingsFragment.class, PetsFragment.class};

    // PETS
    @Test
    public void s01_addPet() {
        open(MainActivity.class);
        tap(R.id.btnAddFirst);
        waitForScreen(PetFormActivity.class);

        tap(R.id.btnSave);
        seeError(R.id.tilName, R.string.err_pet_name_empty);
        seeError(R.id.tilBirthDate, R.string.err_birth_date_empty);
        seeError(R.id.tilWeight, R.string.err_weight_empty);

        type(R.id.etName, "Pamuk");
        tap(withText(text(R.string.species_cat)));
        type(R.id.etBreed, "Tekir");
        tap(R.id.etBirthDate);
        tap(android.R.id.button1);
        type(R.id.etWeight, "4,2");

        rotate(true);
        seeText(R.id.etName, "Pamuk");
        seeText(R.id.etBirthDate, Dates.format(screen(), LocalDate.now().toString()));
        rotate(false);

        tap(R.id.btnSave);
        waitForScreen(MainActivity.class);
        seeText(R.id.tvPetName, "Pamuk");

        Pet saved = database().getPets().get(0);
        assertEquals(Species.CAT, saved.species);
        assertEquals(4.2, saved.weight, 0.001);
    }

    @Test
    public void s02_editPet() {
        addPet(1, "Pamuk");
        openPet("Pamuk");
        tap(R.id.btnEdit);
        waitForScreen(PetFormActivity.class);
        seeText(R.id.etName, "Pamuk");

        type(R.id.etWeight, "4.5");
        type(R.id.etNote, "Sakin");
        tap(R.id.btnSave);

        waitForScreen(PetDetailActivity.class);
        seeText(R.id.tvWeight, text(R.string.pet_weight_value, Forms.formatDecimal(4.5)));
        seeText(R.id.tvNote, "Sakin");
    }

    @Test
    public void s10_deletePetWithItsEvents() {
        addPet(1, "Pamuk");
        addPet(2, "Boncuk");
        addEvent(10, 1, "Kuduz", 3, false, RepeatType.NONE);
        openPet("Pamuk");

        tap(R.id.btnDelete);
        tap(R.id.btnDialogConfirm);

        waitForScreen(MainActivity.class);
        seeText(R.id.tvPetName, "Boncuk");
        assertEquals(1, database().getPets().size());
        assertTrue(database().getEvents().isEmpty());
    }

    // EVENTS
    @Test
    public void s03_addEvent() {
        addPet(1, "Pamuk");
        openPet("Pamuk");
        tap(R.id.btnAddEvent);
        waitForScreen(EventFormActivity.class);

        tap(R.id.btnSave);
        seeError(R.id.tilEventTitle, R.string.err_event_title_empty);
        seeError(R.id.tilDate, R.string.err_event_date_empty);

        // Hazır aşılar kediye özel
        String[] vaccines = screen().getResources().getStringArray(R.array.vaccines_cat);
        for (String vaccine : vaccines)
            see(allOf(isAssignableFrom(Chip.class), withText(vaccine)));
        tap(allOf(isAssignableFrom(Chip.class), withText(vaccines[0])));
        seeText(R.id.etEventTitle, vaccines[0]);

        LocalDate day = LocalDate.now().plusDays(3);
        tap(R.id.etDate);
        perform(isAssignableFrom(DatePicker.class), onWidget(DatePicker.class, "tarih seç",
                picker -> picker.updateDate(day.getYear(), day.getMonthValue() - 1, day.getDayOfMonth())));
        tap(android.R.id.button1);
        tap(R.id.spRepeat);
        tap(withText(text(R.string.repeat_monthly)));
        tap(R.id.btnSave);

        waitForScreen(PetDetailActivity.class);
        seeText(R.id.tvEventTitle, vaccines[0]);
        Event saved = database().getEvents().get(0);
        assertEquals(3, saved.getDaysUntil());
        assertEquals(RepeatType.MONTHLY, saved.repeatType);
    }

    @Test
    public void s04_completeRepeatingEventOnce() {
        addPet(1, "Pamuk");
        Event event = addEvent(10, 1, "Kuduz", 1, false, RepeatType.MONTHLY);
        openPet("Pamuk");

        // Hızlı iki dokunuş ikinci bir tekrar oluşturmamalı
        perform(withId(R.id.btnComplete), onWidget(View.class, "iki kez dokun", button -> {
            button.performClick();
            button.performClick();
        }));

        seeText(text(R.string.events_tab_done, 1));
        seeText(text(R.string.events_tab_active, 1));
        List<Event> events = database().getEvents();
        assertEquals(2, events.size());
        Event next = Event.withStatus(events, false).get(0);
        assertEquals(RepeatType.MONTHLY.next(event.dateTime), next.dateTime);
    }

    @Test
    public void s05_editAndDeleteEvent() {
        addPet(1, "Pamuk");
        addEvent(10, 1, "Kuduz", 3, false, RepeatType.NONE);
        addEvent(11, 1, "Karma", 9, false, RepeatType.NONE);
        openPet("Pamuk");

        tap(withText("Kuduz"));
        waitForScreen(EventFormActivity.class);
        seeText(R.id.etEventTitle, "Kuduz");
        type(R.id.etNote, "Sabah aç karnına");
        tap(R.id.btnSave);
        waitForScreen(PetDetailActivity.class);
        assertEquals("Sabah aç karnına", database().getEvent(10).note);

        tap(withText("Karma"));
        waitForScreen(EventFormActivity.class);
        seeText(R.id.etEventTitle, "Karma");
        tap(R.id.btnDelete);
        tap(R.id.btnDialogCancel);
        assertNotNull(database().getEvent(11));
        tap(R.id.btnDelete);
        tap(R.id.btnDialogConfirm);

        waitForScreen(PetDetailActivity.class);
        seeText(text(R.string.events_tab_active, 1));
        assertEquals(1, database().getEvents().size());
    }

    @Test
    public void s12_activeAndDoneTabs() {
        addPet(1, "Pamuk");
        addEvent(10, 1, "Kuduz", 3, false, RepeatType.NONE);
        addEvent(11, 1, "Karma", -5, true, RepeatType.NONE);
        openPet("Pamuk");
        seeText(R.id.tvEventTitle, "Kuduz");

        tap(withText(text(R.string.events_tab_done, 1)));
        seeText(R.id.tvEventTitle, "Karma");
        rotate(true);
        seeText(R.id.tvEventTitle, "Karma");
        rotate(false);
    }

    // SHARE
    @Test
    public void s08_shareCareSummary() {
        addPet(1, "Pamuk");
        addEvent(10, 1, "Kuduz", 3, false, RepeatType.NONE);
        addEvent(11, 1, "Karma", -5, true, RepeatType.NONE);
        openPet("Pamuk");
        seeText(R.id.tvEventTitle, "Kuduz");

        // Sistem penceresi açılmadan giden Intent yakalanır
        AtomicReference<Intent> sent = new AtomicReference<>();
        Instrumentation.ActivityMonitor monitor = new Instrumentation.ActivityMonitor() {
            @Override
            public Instrumentation.ActivityResult onStartActivity(Intent intent) {
                if (!Intent.ACTION_CHOOSER.equals(intent.getAction()))
                    return null;
                sent.set(intent.getParcelableExtra(Intent.EXTRA_INTENT));
                return new Instrumentation.ActivityResult(Activity.RESULT_OK, null);
            }
        };
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        instrumentation.addMonitor(monitor);
        try {
            tap(R.id.btnShare);
            waitUntil("paylaşım açılmadı", () -> sent.get() != null);
        } finally {
            instrumentation.removeMonitor(monitor);
        }

        assertEquals(Intent.ACTION_SEND, sent.get().getAction());
        String summary = sent.get().getStringExtra(Intent.EXTRA_TEXT);
        for (String part : new String[]{"Pamuk", "Tekir", "Kuduz", "Karma",
                text(R.string.share_upcoming), text(R.string.share_done)})
            assertTrue(part, summary.contains(part));
    }

    // SETTINGS
    @Test
    public void s09_languageAndTheme() {
        open(MainActivity.class);
        tap(R.id.nav_settings);
        String before = text(R.string.nav_settings);

        tap(R.id.rowLanguage);
        waitUntil("dil değişmedi", () -> !text(R.string.nav_settings).equals(before));
        assertNotEquals(before, text(R.string.nav_settings));
        tap(R.id.rowLanguage);
        waitUntil("dil geri dönmedi", () -> text(R.string.nav_settings).equals(before));

        tap(withContentDescription(text(R.string.theme_dark)));
        waitUntil("koyu tema açılmadı", this::isDark);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, new AppSettings(context).getThemeMode());
        tap(withContentDescription(text(R.string.theme_light)));
        waitUntil("açık tema açılmadı", () -> !isDark());
    }

    // ALL SCREENS
    @Test
    public void s14_rotateAllTabs() {
        addPet(1, "Pamuk");
        open(MainActivity.class);
        for (int i = 0; i < TABS.length; i++) {
            openTab(i);
            rotate(true);
            waitForTab(i);
            rotate(false);
            waitForTab(i);
        }
    }

    @Test
    public void s15_darkThemeOnAllTabs() {
        addPet(1, "Pamuk");
        onMain(() -> new AppSettings(context).setThemeMode(AppCompatDelegate.MODE_NIGHT_YES));
        open(MainActivity.class);
        waitUntil("koyu tema açılmadı", this::isDark);
        for (int i = 0; i < TABS.length; i++)
            openTab(i);
    }

    // DAILY TASKS
    @Test
    public void s20_todayIsOneList() {
        open(MainActivity.class);
        tap(R.id.nav_today);
        see(withId(R.id.progressCard));
        seeText(text(R.string.today_section_tasks));
        for (DailyTask task : DailyTask.values())
            seeText(text(task.titleRes));
    }

    @Test
    public void s21_toggleFixedTasks() {
        open(MainActivity.class);
        tap(R.id.nav_today);
        seeText(R.id.tvProgress, text(R.string.today_progress, 0, 3));

        tap(inTaskRow(R.id.swActive, text(R.string.task_groom)));
        seeText(R.id.tvProgress, text(R.string.today_progress, 0, 4));
        tap(inTaskRow(R.id.cbDone, text(R.string.task_food)));
        seeText(R.id.tvProgress, text(R.string.today_progress, 1, 4));
        tap(inTaskRow(R.id.cbDone, text(R.string.task_food)));
        seeText(R.id.tvProgress, text(R.string.today_progress, 0, 4));
    }

    @Test
    public void s22_changeTaskTime() {
        open(MainActivity.class);
        tap(R.id.nav_today);
        tap(withText(text(R.string.task_water)));
        perform(withId(R.id.timePicker), onWidget(TimePicker.class, "saati 10 yap", picker -> picker.setHour(10)));
        tap(R.id.btnDialogConfirm);

        seeText(text(R.string.task_info, Dates.formatTime(10, 0)));
        assertEquals(10, database().getTask(DailyTask.WATER.getId()).hour);
    }

    // GUEST
    @Test
    public void s23_guestDataIsDeletedOnSignOut() {
        open(LoginActivity.class);
        tap(R.id.btnGuest);
        waitForScreen(MainActivity.class);
        see(withId(R.id.emptyState));
        addPet(1, "Pamuk");
        addEvent(10, 1, "Kuduz", 3, false, RepeatType.NONE);

        tap(R.id.nav_settings);
        tap(R.id.btnLogout);
        seeText(R.id.tvDialogMessage, text(R.string.logout_message_guest));
        tap(R.id.btnDialogConfirm);

        waitForScreen(LoginActivity.class);
        tap(R.id.btnGuest);
        waitForScreen(MainActivity.class);
        see(withId(R.id.emptyState));
        assertTrue(database().getPets().isEmpty());
        assertTrue(database().getEvents().isEmpty());
    }

    // NAVIGATION
    private void openPet(String name) {
        open(MainActivity.class);
        tap(withText(name));
        waitForScreen(PetDetailActivity.class);
        seeText(R.id.tvName, name);
    }

    private void openTab(int index) {
        tap(TABS[index]);
        waitForTab(index);
    }

    private void waitForTab(int index) {
        waitUntil(TAB_SCREENS[index].getSimpleName() + " açılmadı", () -> {
            Activity activity = screen();
            AtomicReference<Fragment> tab = new AtomicReference<>();
            onMain(() -> tab.set(((MainActivity) activity).getSupportFragmentManager()
                    .findFragmentById(R.id.fragmentContainer)));
            return TAB_SCREENS[index].isInstance(tab.get()) && tab.get().getView() != null;
        });
    }

    private boolean isDark() {
        int mode = screen().getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }
}
