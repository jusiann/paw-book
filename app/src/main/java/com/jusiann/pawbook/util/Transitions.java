package com.jusiann.pawbook.util;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.core.app.ActivityOptionsCompat;
import androidx.core.util.Pair;

/**
 * Ekranlar arası geçişler.
 * Açılış → Giriş → Kayıt arasında logo ve uygulama adı aynı yerden kayarak geçer,
 * giriş sonrası ve çıkışta ekranlar yumuşakça belirir.
 */
public final class Transitions {

    // Ortak öğe adları, layout'lardaki android:transitionName ile aynı olmalı
    public static final String LOGO = "logo";
    public static final String WORDMARK = "wordmark";

    private static final long REVEAL_DURATION_MS = 320;
    private static final long REVEAL_DELAY_MS = 120;
    private static final long REVEAL_STAGGER_MS = 60;
    private static final int REVEAL_OFFSET_DP = 24;

    private Transitions() {
    }

    /** Logo ve adı ortak öğe olarak taşıyarak yeni ekranı açar. */
    @SuppressWarnings("unchecked")
    public static void startWithLogo(Activity from, Intent intent, View logo, View wordmark) {
        ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(from,
                Pair.create(logo, LOGO),
                Pair.create(wordmark, WORDMARK));
        from.startActivity(intent, options.toBundle());
    }

    /** Yeni ekranı solarak açar. Giriş sonrası ana ekrana geçişte ve çıkışta kullanılır. */
    public static void startWithFade(Activity from, Intent intent) {
        ActivityOptionsCompat options = ActivityOptionsCompat.makeCustomAnimation(from,
                android.R.anim.fade_in, android.R.anim.fade_out);
        from.startActivity(intent, options.toBundle());
    }

    /** Görünümleri sırayla, hafifçe aşağıdan yukarı kayarak gösterir. */
    public static void revealUp(View... views) {
        float offset = REVEAL_OFFSET_DP * views[0].getResources().getDisplayMetrics().density;
        long delay = REVEAL_DELAY_MS;
        for (View view : views) {
            view.setAlpha(0f);
            view.setTranslationY(offset);
            view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(REVEAL_DURATION_MS)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
            delay += REVEAL_STAGGER_MS;
        }
    }
}
