package com.jusiann.pawbook.scenario;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.VISIBLE;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.hasSibling;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.any;

import android.Manifest;
import android.app.Activity;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventType;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.Dates;

import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;

import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

// Senaryolar misafir olarak, boş bir yerel veritabanıyla başlar; hesap gerekmez
abstract class ScenarioSupport {
    private static final long TIMEOUT_MS = 10000;
    private static final long RETRY_MS = 100;
    private static final long ROTATION_MS = 1500;

    protected Context context;
    private Instrumentation instrumentation;
    private LocaleListCompat startLocales;

    @Before
    public void startAsGuest() {
        instrumentation = InstrumentationRegistry.getInstrumentation();
        context = instrumentation.getTargetContext();

        // İzin pencereleri dokunmaları kapatır
        UiAutomation automation = instrumentation.getUiAutomation();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            automation.grantRuntimePermission(context.getPackageName(), Manifest.permission.POST_NOTIFICATIONS);
        automation.grantRuntimePermission(context.getPackageName(), Manifest.permission.ACCESS_COARSE_LOCATION);
        automation.grantRuntimePermission(context.getPackageName(), Manifest.permission.ACCESS_FINE_LOCATION);

        startLocales = AppCompatDelegate.getApplicationLocales();
        new AuthController(context).loginAsGuest();
        database();
        LocalDatabase.deleteCurrent(context);
    }

    @After
    public void restoreDevice() {
        instrumentation.runOnMainSync(() -> {
            AppCompatDelegate.setApplicationLocales(startLocales);
            new AppSettings(context).setThemeMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        });
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            for (Stage stage : EnumSet.range(Stage.CREATED, Stage.STOPPED))
                for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage))
                    activity.finish();
        });
        instrumentation.waitForIdleSync();
    }

    // SCREENS
    protected void open(Class<? extends Activity> screen) {
        instrumentation.startActivitySync(new Intent(context, screen)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    protected Activity screen() {
        AtomicReference<Activity> current = new AtomicReference<>();
        waitUntil("açık ekran yok", () -> {
            instrumentation.runOnMainSync(() -> {
                Collection<Activity> resumed =
                        ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED);
                current.set(resumed.isEmpty() ? null : resumed.iterator().next());
            });
            return current.get() != null;
        });
        return current.get();
    }

    protected void waitForScreen(Class<? extends Activity> expected) {
        waitUntil(expected.getSimpleName() + " açılmadı", () -> expected.isInstance(screen()));
    }

    protected void rotate(boolean landscape) {
        Activity activity = screen();
        int target = landscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        int expected = landscape ? Configuration.ORIENTATION_LANDSCAPE
                : Configuration.ORIENTATION_PORTRAIT;
        instrumentation.runOnMainSync(() -> activity.setRequestedOrientation(target));
        waitUntil("ekran dönmedi", () -> screen().getResources().getConfiguration().orientation == expected);
        // Sistemin dönme animasyonu bitmeden yapılan dokunuş yanlış yere gider
        SystemClock.sleep(ROTATION_MS);
    }

    protected String text(int res, Object... args) {
        return screen().getString(res, args);
    }

    protected void onMain(Runnable task) {
        instrumentation.runOnMainSync(task);
    }

    // WAITING
    // Controller'lar arka planda çalışır, Espresso onları beklemez
    protected void waitUntil(String message, BooleanSupplier condition) {
        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MS;
        while (!condition.getAsBoolean()) {
            if (SystemClock.uptimeMillis() > deadline)
                throw new AssertionError(message);
            SystemClock.sleep(RETRY_MS);
        }
    }

    private void retry(Runnable step) {
        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MS;
        while (true) {
            try {
                step.run();
                return;
            } catch (RuntimeException | AssertionError e) {
                if (SystemClock.uptimeMillis() > deadline)
                    throw e;
                SystemClock.sleep(RETRY_MS);
            }
        }
    }

    // ACTIONS
    protected void tap(Matcher<View> view) {
        retry(() -> onView(view).perform(reveal(), click()));
    }

    protected void tap(int id) {
        tap(allOf(withId(id), withEffectiveVisibility(VISIBLE)));
    }

    protected void type(int id, String value) {
        retry(() -> onView(withId(id)).perform(reveal(), replaceText(value)));
        closeSoftKeyboard();
    }

    protected void perform(Matcher<View> view, ViewAction action) {
        retry(() -> onView(view).perform(action));
    }

    protected void see(Matcher<View> view) {
        retry(() -> onView(view).check(matches(withEffectiveVisibility(VISIBLE))));
    }

    protected void seeText(String value) {
        see(allOf(withText(value), withEffectiveVisibility(VISIBLE)));
    }

    protected void seeText(int id, String value) {
        retry(() -> onView(withId(id)).check(matches(allOf(withText(value), withEffectiveVisibility(VISIBLE)))));
    }

    protected void seeError(int fieldId, int messageRes) {
        String expected = text(messageRes);
        waitUntil("beklenen hata yok: " + expected, () -> {
            CharSequence error = ((TextInputLayout) screen().findViewById(fieldId)).getError();
            return error != null && expected.contentEquals(error);
        });
    }

    protected static Matcher<View> inTaskRow(int id, String title) {
        return allOf(withId(id), hasSibling(hasDescendant(withText(title))));
    }

    protected static <T extends View> ViewAction onWidget(Class<T> type, String description,
                                                          Consumer<T> action) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isAssignableFrom(type);
            }

            @Override
            public String getDescription() {
                return description;
            }

            @Override
            public void perform(UiController controller, View view) {
                action.accept(type.cast(view));
                controller.loopMainThreadUntilIdle();
            }
        };
    }

    private static ViewAction reveal() {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return any(View.class);
            }

            @Override
            public String getDescription() {
                return "görünür yere kaydır";
            }

            @Override
            public void perform(UiController controller, View view) {
                view.requestRectangleOnScreen(new Rect(0, 0, view.getWidth(), view.getHeight()), true);
                controller.loopMainThreadUntilIdle();
            }
        };
    }

    // DATA
    protected LocalDatabase database() {
        return LocalDatabase.getInstance(context);
    }

    protected Pet addPet(long id, String name) {
        Pet pet = new Pet(id, name, Species.CAT, "Tekir", "2022-05-01", 4.2, "");
        database().savePet(pet);
        return pet;
    }

    protected Event addEvent(long id, long petId, String title, int daysLater, boolean done, RepeatType repeat) {
        long time = Dates.toMillis(LocalDate.now().plusDays(daysLater).toString(), 10, 0);
        Event event = new Event(id, petId, EventType.VACCINE, title, time, "", done, repeat, System.currentTimeMillis());
        database().saveEvent(event);
        return event;
    }
}
