package com.jusiann.pawbook.view.main;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.notification.NotificationScheduler;
import com.jusiann.pawbook.util.Transitions;
import com.jusiann.pawbook.view.auth.LoginActivity;
import com.jusiann.pawbook.view.calendar.CalendarFragment;
import com.jusiann.pawbook.view.common.BaseActivity;
import com.jusiann.pawbook.view.pet.PetsFragment;
import com.jusiann.pawbook.view.settings.SettingsFragment;
import com.jusiann.pawbook.view.today.TodayFragment;
import com.jusiann.pawbook.view.vet.VetsFragment;

public class MainActivity extends BaseActivity {
    private static final String BACK_STACK_TAB = "tab";

    private NavigationBarView nav;
    private User user;

    public static Intent newIntent(Context context) {
        return new Intent(context, MainActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_main, false);

        user = new AuthController(this).getCurrentUser();
        if (user == null) {
            openLogin();
            return;
        }

        nav = findViewById(R.id.bottomNav);
        nav.setItemActiveIndicatorEnabled(false);
        nav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        getSupportFragmentManager().addOnBackStackChangedListener(this::syncNav);

        if (savedInstanceState == null) {
            showTab(R.id.nav_pets);
            askNotificationPermission();
            NotificationScheduler scheduler = new NotificationScheduler(this);
            new Thread(scheduler::syncAll).start();
        } else {
            syncNav();
        }
    }

    // TABS
    private void showTab(int itemId) {
        FragmentManager fragments = getSupportFragmentManager();
        Fragment current = fragments.findFragmentById(R.id.fragmentContainer);
        String tag = tagFor(itemId);
        if (current != null && tag.equals(current.getTag()))
            return;

        fragments.popBackStack(BACK_STACK_TAB, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        if (itemId == R.id.nav_pets && current != null)
            return;

        FragmentTransaction transaction = fragments.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, createTab(itemId), tag);
        if (itemId != R.id.nav_pets)
            transaction.addToBackStack(BACK_STACK_TAB);
        transaction.commit();
    }

    private Fragment createTab(int itemId) {
        if (itemId == R.id.nav_today)
            return new TodayFragment();
        if (itemId == R.id.nav_calendar)
            return new CalendarFragment();
        if (itemId == R.id.nav_vets)
            return new VetsFragment();
        if (itemId == R.id.nav_settings)
            return new SettingsFragment();
        return PetsFragment.newInstance(user.getDisplayName());
    }

    private static String tagFor(int itemId) {
        return "tab_" + itemId;
    }

    private void syncNav() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        int itemId = R.id.nav_pets;
        if (current != null && current.getTag() != null)
            for (int i = 0; i < nav.getMenu().size(); i++) {
                MenuItem item = nav.getMenu().getItem(i);
                if (tagFor(item.getItemId()).equals(current.getTag()))
                    itemId = item.getItemId();
            }
        nav.getMenu().findItem(itemId).setChecked(true);
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Transitions.startWithFade(this, intent);
    }

    @Override
    protected View snackbarAnchor() {
        return nav instanceof BottomNavigationView ? nav : null;
    }
}
