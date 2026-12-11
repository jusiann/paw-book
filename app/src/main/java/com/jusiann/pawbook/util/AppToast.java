package com.jusiann.pawbook.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.jusiann.pawbook.R;

public final class AppToast {
    private static final int OFFSET_Y_DP = 96;

    private AppToast() {
    }

    @SuppressLint("InflateParams")
    @SuppressWarnings("deprecation")
    public static void show(Context context, int iconRes, int messageRes) {
        View view = LayoutInflater.from(context).inflate(R.layout.toast_pawbook, null);
        ((ImageView) view.findViewById(R.id.ivToastIcon)).setImageResource(iconRes);
        ((TextView) view.findViewById(R.id.tvToastText)).setText(messageRes);

        Toast toast = new Toast(context.getApplicationContext());
        toast.setView(view);
        toast.setDuration(Toast.LENGTH_LONG);
        int offset = Math.round(OFFSET_Y_DP * context.getResources().getDisplayMetrics().density);
        toast.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, offset);
        toast.show();
    }
}
