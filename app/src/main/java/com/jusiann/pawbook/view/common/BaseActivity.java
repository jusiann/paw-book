package com.jusiann.pawbook.view.common;

import android.Manifest;
import android.os.Build;
import android.util.Log;
import android.view.View;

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
    private static final String TAG = "Lifecycle";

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

    // LIFECYCLE
    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, getClass().getSimpleName() + " onStart");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, getClass().getSimpleName() + " onRestart");
    }

    @Override
    protected void onPause() {
        Log.d(TAG, getClass().getSimpleName() + " onPause");
        super.onPause();
    }

    @Override
    protected void onStop() {
        Log.d(TAG, getClass().getSimpleName() + " onStop");
        super.onStop();
    }

    // MESSAGES
    public void showError(int messageRes) {
        snackbar(getString(messageRes)).show();
    }

    public void showAction(String message, int actionRes, Runnable action) {
        snackbar(message).setAction(actionRes, v -> action.run()).show();
    }

    private Snackbar snackbar(String message) {
        Snackbar snackbar = Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_LONG);
        View anchor = snackbarAnchor();
        if (anchor != null)
            snackbar.setAnchorView(anchor);
        return snackbar;
    }

    protected View snackbarAnchor() {
        return null;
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
