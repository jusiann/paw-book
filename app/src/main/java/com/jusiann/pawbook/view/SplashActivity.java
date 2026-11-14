package com.jusiann.pawbook.view;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.util.Transitions;

/**
 * Açılış ekranı: logoyu kısa süre gösterir, kayıtlı oturum varsa Ana ekrana, yoksa Girişe yönlendirir.
 */
public class SplashActivity extends AppCompatActivity {

    // Logo en az bu kadar görünür. Oturum kontrolü aynı anda başlar, ikisi bitince geçilir.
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
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        authController = new AuthController(this);
        ivLogo = findViewById(R.id.ivLogo);
        tvAppName = findViewById(R.id.tvAppName);
        startedAt = SystemClock.uptimeMillis();
        checkSession();
    }

    // OTURUM KONTROLÜ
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
            Transitions.startWithFade(this, new Intent(this, HomeActivity.class));
        else
            Transitions.startWithLogo(this, new Intent(this, LoginActivity.class), ivLogo, tvAppName);
        navigated = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Geçiş animasyonu bittikten sonra kapanır, geri tuşuyla açılış ekranına dönülmez
        if (navigated)
            finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Ekran döndürülürse ya da kapanırsa bekleyen geçiş iptal edilir
        handler.removeCallbacksAndMessages(null);
    }
}
