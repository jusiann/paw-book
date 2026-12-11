package com.jusiann.pawbook.view.common;

import android.Manifest;
import android.os.Build;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.notification.NotificationReceiver;

public abstract class BaseActivity extends AppCompatActivity {
    private boolean offlineShown;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

    protected void setScreen(int layoutRes, boolean withKeyboard) {
        EdgeToEdge.enable(this);
        setContentView(layoutRes);
        int types = WindowInsetsCompat.Type.systemBars() | (withKeyboard ? WindowInsetsCompat.Type.ime() : 0);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(types);
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    public void showError(int messageRes) {
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    public void showLoadError(int messageRes) {
        if (messageRes != R.string.err_network) {
            showError(messageRes);
            return;
        }
        if (offlineShown)
            return;
        offlineShown = true;
        showError(R.string.err_offline_cached);
    }

    protected void askNotificationPermission() {
        NotificationReceiver.createChannel(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && new AppSettings(this).isNotificationsEnabled() && !NotificationReceiver.hasPermission(this))
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
    }
}
