package com.jusiann.pawbook.view.common;

import android.Manifest;
import android.graphics.Rect;
import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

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
    private static final int UNDO_MILLIS = 5000;

    private static final int KEYBOARD_SETTLE_MS = 250;
    private static final int FOCUS_MARGIN_DP = 24;

    private boolean offlineShown;
    private PendingDelete pendingDelete;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

    protected void setScreen(int layoutRes, boolean withKeyboard) {
        EdgeToEdge.enable(this);
        setContentView(layoutRes);
        int types = WindowInsetsCompat.Type.systemBars() | (withKeyboard ? WindowInsetsCompat.Type.ime() : 0);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(types);
            if (v instanceof ScrollView) {
                // Padding, ScrollView'in odaktaki alanı kaydırma hesabını bozar; boşluk margin olarak verilir
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
                params.setMargins(bars.left, bars.top, bars.right, bars.bottom);
                v.setLayoutParams(params);
            } else {
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            }
            if (withKeyboard && insets.isVisible(WindowInsetsCompat.Type.ime()))
                keepFocusVisible(v);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    // KEYBOARD
    private void keepFocusVisible(View root) {
        root.postDelayed(() -> {
            View focus = getCurrentFocus();
            if (focus == null)
                return;
            int margin = (int) (FOCUS_MARGIN_DP * getResources().getDisplayMetrics().density);
            focus.requestRectangleOnScreen(new Rect(0, 0, focus.getWidth(), focus.getHeight() + margin), false);
        }, KEYBOARD_SETTLE_MS);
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
        commitPendingDelete();
        super.onStop();
    }

    protected boolean isScreenAlive() {
        return !isFinishing() && !isDestroyed();
    }

    // MESSAGES
    public void showError(int messageRes) {
        if (!isScreenAlive())
            return;
        snackbar(getString(messageRes)).show();
    }

    public void showAction(String message, int actionRes, Runnable action) {
        if (!isScreenAlive())
            return;
        snackbar(message).setAction(actionRes, v -> action.run()).show();
    }

    public void showUndo(int messageRes, Runnable onUndo, Runnable onCommit) {
        commitPendingDelete();
        PendingDelete pending = new PendingDelete(onCommit);
        pendingDelete = pending;
        snackbar(getString(messageRes))
                .setDuration(UNDO_MILLIS)
                .setAction(R.string.btn_undo, v -> {
                    pending.cancel();
                    onUndo.run();
                })
                .addCallback(new Snackbar.Callback() {
                    @Override
                    public void onDismissed(Snackbar snackbar, int event) {
                        pending.commit();
                    }
                })
                .show();
    }

    private void commitPendingDelete() {
        if (pendingDelete == null)
            return;
        PendingDelete pending = pendingDelete;
        pendingDelete = null;
        pending.commit();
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
        showLoadError(messageRes, null);
    }

    public void showLoadError(int messageRes, Runnable onRetry) {
        if (messageRes != R.string.err_network) {
            showRetryableError(messageRes, onRetry);
            return;
        }
        if (offlineShown)
            return;
        offlineShown = true;
        showRetryableError(R.string.err_offline_cached, onRetry);
    }

    private void showRetryableError(int messageRes, Runnable onRetry) {
        if (onRetry == null) {
            showError(messageRes);
            return;
        }
        showAction(getString(messageRes), R.string.vets_retry, () -> {
            offlineShown = false;
            onRetry.run();
        });
    }

    protected void askNotificationPermission() {
        NotificationReceiver.createChannel(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && new AppSettings(this).isNotificationsEnabled() && !NotificationReceiver.hasPermission(this))
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    // PENDING DELETE
    private static class PendingDelete {
        private final Runnable onCommit;
        private boolean finished;

        PendingDelete(Runnable onCommit) {
            this.onCommit = onCommit;
        }

        void commit() {
            if (finished)
                return;
            finished = true;
            onCommit.run();
        }

        void cancel() {
            finished = true;
        }
    }
}
