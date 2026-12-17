package com.jusiann.pawbook.util;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.jusiann.pawbook.R;

public final class AppToast {
    private static final int GAP_DP = 8;
    private static final int DEFAULT_OFFSET_DP = 104;
    private static final int LONG_MESSAGE_LENGTH = 30;

    private AppToast() {
    }

    public static void show(Context context, int messageRes) {
        show(context, R.drawable.ic_check, messageRes);
    }

    @SuppressLint("InflateParams")
    @SuppressWarnings("deprecation")
    public static void show(Context context, int iconRes, int messageRes) {
        // Uygulama bağlamının teması yok, tema elle verilir
        Context themed = new ContextThemeWrapper(context.getApplicationContext(), R.style.Theme_PawBook);
        View view = LayoutInflater.from(themed).inflate(R.layout.toast_pawbook, null);
        String message = context.getString(messageRes);
        ((ImageView) view.findViewById(R.id.ivToastIcon)).setImageResource(iconRes);
        ((TextView) view.findViewById(R.id.tvToastText)).setText(message);

        Toast toast = new Toast(context.getApplicationContext());
        toast.setView(view);
        toast.setDuration(message.length() > LONG_MESSAGE_LENGTH ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.BOTTOM | Gravity.FILL_HORIZONTAL, 0, offset(context));
        toast.show();
    }

    // Alt menü varsa onun üstünde durur
    private static int offset(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        View nav = context instanceof Activity ? ((Activity) context).findViewById(R.id.bottomNav) : null;
        if (!(nav instanceof BottomNavigationView))
            return Math.round(DEFAULT_OFFSET_DP * density);
        int[] top = new int[2];
        nav.getLocationInWindow(top);
        return nav.getRootView().getHeight() - top[1] + Math.round(GAP_DP * density);
    }
}
