package com.jusiann.pawbook.util;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.animation.ObjectAnimator;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;

import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;

import java.util.HashSet;
import java.util.Set;

import androidx.core.app.ActivityOptionsCompat;
import androidx.core.util.Pair;

public final class Transitions {
    public static final String LOGO = "logo";
    public static final String WORDMARK = "wordmark";

    private static final long REVEAL_DURATION_MS = 320;
    private static final long REVEAL_DELAY_MS = 120;
    private static final long REVEAL_STAGGER_MS = 60;
    private static final int REVEAL_OFFSET_DP = 24;
    private static final long PROGRESS_DURATION_MS = 450;
    private static final Set<String> REVEALED = new HashSet<>();
    private static final long POP_DURATION_MS = 260;
    private static final float POP_SCALE = 0.7f;
    private static final float POP_OVERSHOOT = 3f;

    private Transitions() {
    }

    @SuppressWarnings("unchecked")
    public static void startWithLogo(Activity from, Intent intent, View logo, View wordmark) {
        ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(from,
                Pair.create(logo, LOGO),
                Pair.create(wordmark, WORDMARK));
        from.startActivity(intent, options.toBundle());
    }

    public static void startWithFade(Activity from, Intent intent) {
        ActivityOptionsCompat options = ActivityOptionsCompat.makeCustomAnimation(from,
                android.R.anim.fade_in, android.R.anim.fade_out);
        from.startActivity(intent, options.toBundle());
    }

    public static void revealOnce(Object screen, RecyclerView list, View... views) {
        if (!REVEALED.add(screen.getClass().getName()))
            return;
        revealUp(views);
        if (list != null)
            list.setLayoutAnimation(AnimationUtils.loadLayoutAnimation(list.getContext(), R.anim.list_reveal));
    }

    public static void revealUp(View... views) {
        if (views.length == 0)
            return;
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

    // SMALL EFFECTS
    public static void animateProgress(ProgressBar bar, int to) {
        ObjectAnimator.ofInt(bar, "progress", bar.getProgress(), to)
                .setDuration(PROGRESS_DURATION_MS)
                .start();
    }

    public static void pop(View view) {
        view.setScaleX(POP_SCALE);
        view.setScaleY(POP_SCALE);
        view.animate().scaleX(1f).scaleY(1f).setDuration(POP_DURATION_MS)
                .setInterpolator(new OvershootInterpolator(POP_OVERSHOOT)).start();
    }
}
