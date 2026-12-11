package com.jusiann.pawbook.view.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.ImageView;
import android.widget.TextView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.util.Transitions;
import com.jusiann.pawbook.view.common.BaseActivity;
import com.jusiann.pawbook.view.main.MainActivity;

public class SplashActivity extends BaseActivity {
    private static final long SPLASH_MIN_MS = 700;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ImageView ivLogo;
    private TextView tvAppName;
    private AuthController authController;
    private boolean navigated;
    private long startedAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_splash, false);

        authController = new AuthController(this);
        ivLogo = findViewById(R.id.ivLogo);
        tvAppName = findViewById(R.id.tvAppName);
        startedAt = SystemClock.uptimeMillis();
        checkSession();
    }

    // SESSION CHECK
    private void checkSession() {
        authController.restoreSession(loggedIn -> {
            long elapsed = SystemClock.uptimeMillis() - startedAt;
            handler.postDelayed(() -> navigate(loggedIn), Math.max(0, SPLASH_MIN_MS - elapsed));
        });
    }

    private void navigate(boolean loggedIn) {
        if (isFinishing() || isDestroyed())
            return;
        if (loggedIn)
            Transitions.startWithFade(this, new Intent(this, MainActivity.class));
        else
            Transitions.startWithLogo(this, new Intent(this, LoginActivity.class), ivLogo, tvAppName);
        navigated = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (navigated)
            finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
