package com.jusiann.pawbook.view.settings;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.notification.NotificationReceiver;
import com.jusiann.pawbook.notification.NotificationScheduler;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Language;
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.auth.LoginActivity;
import com.jusiann.pawbook.view.SegmentedSwitch;
import com.jusiann.pawbook.view.TabFragment;
import com.jusiann.pawbook.widget.PetWidgetProvider;

public class SettingsFragment extends TabFragment {
    private TextView tvUserName;
    private TextView tvUserEmail;
    private Spinner spWarnDays;
    private SegmentedSwitch themeSwitch;
    private MaterialSwitch swNotifications;
    private TextView tvNotificationsHint;
    private View rowLanguage;
    private MaterialButton btnLogout;

    private AuthController authController;
    private AppSettings settings;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted && isViewAlive()) {
                    swNotifications.setChecked(false);
                    AppToast.show(requireContext(), R.drawable.ic_notification, R.string.settings_notifications_denied);
                }
            });

    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        authController = new AuthController(requireContext());
        settings = new AppSettings(requireContext());

        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserEmail = view.findViewById(R.id.tvUserEmail);
        spWarnDays = view.findViewById(R.id.spWarnDays);
        themeSwitch = view.findViewById(R.id.themeSwitch);
        swNotifications = view.findViewById(R.id.swNotifications);
        tvNotificationsHint = view.findViewById(R.id.tvNotificationsHint);
        rowLanguage = view.findViewById(R.id.rowLanguage);
        btnLogout = view.findViewById(R.id.btnLogout);

        showSettings();
        spWarnDays.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int days = AppSettings.WARN_DAYS_OPTIONS[position];
                if (days == settings.getWarnDays())
                    return;
                settings.setWarnDays(days);
                resyncNotifications();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        themeSwitch.setOnChanged(index -> themeSwitch.postDelayed(
                () -> settings.setThemeMode(AppSettings.THEME_OPTIONS[index]), SegmentedSwitch.SLIDE_MS));
        swNotifications.setOnCheckedChangeListener((button, checked) -> setNotifications(checked));
        rowLanguage.setOnClickListener(e -> Language.toggle());
        btnLogout.setOnClickListener(e -> confirmLogout());
        Animations.revealOnce(this, null, view.findViewById(R.id.settingsContent));
    }

    // DATA
    private void showSettings() {
        User user = authController.getCurrentUser();
        if (user != null) {
            tvUserName.setText(user.isGuest() ? getString(R.string.guest_name) : user.getDisplayName());
            tvUserEmail.setText(user.isGuest() ? getString(R.string.guest_account) : user.email);
        }

        int[] options = AppSettings.WARN_DAYS_OPTIONS;
        String[] labels = new String[options.length];
        int selected = 0;
        for (int i = 0; i < options.length; i++) {
            labels[i] = getResources().getQuantityString(R.plurals.days_count, options[i], options[i]);
            if (options[i] == settings.getWarnDays())
                selected = i;
        }
        spWarnDays.setAdapter(new ArrayAdapter<>(requireContext(), R.layout.item_spinner, labels));
        spWarnDays.setSelection(selected, false);

        themeSwitch.setIcons(
                new int[]{R.drawable.ic_theme_system, R.drawable.ic_theme_light, R.drawable.ic_theme_dark},
                new int[]{R.string.theme_system, R.string.theme_light, R.string.theme_dark});
        for (int i = 0; i < AppSettings.THEME_OPTIONS.length; i++)
            if (AppSettings.THEME_OPTIONS[i] == settings.getThemeMode())
                themeSwitch.setSelectedIndex(i);

        swNotifications.setChecked(settings.isNotificationsEnabled() && NotificationReceiver.hasPermission(requireContext()));
    }

    // NOTIFICATIONS
    private void setNotifications(boolean enabled) {
        settings.setNotificationsEnabled(enabled);
        if (enabled && !NotificationReceiver.hasPermission(requireContext()))
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        resyncNotifications();
    }

    private void resyncNotifications() {
        Context app = requireContext().getApplicationContext();
        NotificationScheduler scheduler = new NotificationScheduler(app);
        new Thread(() -> {
            if (settings.isNotificationsEnabled())
                scheduler.syncAll();
            else
                scheduler.cancelAll();
            PetWidgetProvider.updateAll(app);
        }).start();
    }

    // SIGN OUT
    private void confirmLogout() {
        User user = authController.getCurrentUser();
        int message = user != null && user.isGuest() ? R.string.logout_message_guest : R.string.logout_message;
        AppDialog.confirm(requireActivity(), R.drawable.ic_logout, R.string.logout_title, message,
                R.string.btn_logout, this::logout);
    }

    private void logout() {
        btnLogout.setEnabled(false);
        Context app = requireContext().getApplicationContext();
        authController.logout(() -> {
            AppToast.show(app, R.drawable.ic_logout, R.string.logout_done);
            if (getActivity() == null)
                return;
            Intent intent = new Intent(app, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            Animations.startWithFade(getActivity(), intent);
        });
    }
}
