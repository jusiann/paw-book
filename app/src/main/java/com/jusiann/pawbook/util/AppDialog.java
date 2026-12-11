package com.jusiann.pawbook.util;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.TimePicker;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;

import java.util.function.BiConsumer;

public final class AppDialog {
    private static final int MAX_WIDTH_DP = 400;
    private static final int SIDE_MARGIN_DP = 24;

    private AppDialog() {
    }

    public static void confirm(Activity activity, int iconRes, int titleRes, int messageRes, int confirmRes,
                               Runnable onConfirm) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_confirm, null);
        ImageView ivIcon = view.findViewById(R.id.ivDialogIcon);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        MaterialButton btnCancel = view.findViewById(R.id.btnDialogCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnDialogConfirm);

        if (iconRes == 0)
            ivIcon.setVisibility(View.GONE);
        else
            ivIcon.setImageResource(iconRes);
        tvTitle.setText(titleRes);
        tvMessage.setText(messageRes);
        btnConfirm.setText(confirmRes);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.ThemeOverlay_PawBook_Dialog)
                .setView(view)
                .create();

        btnCancel.setOnClickListener(e -> dialog.dismiss());
        btnConfirm.setOnClickListener(e -> {
            dialog.dismiss();
            onConfirm.run();
        });

        show(activity, dialog);
    }

    // TIME PICKER
    public static void pickTime(Activity activity, int iconRes, String title, int hour, int minute,
                                BiConsumer<Integer, Integer> onPicked) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_time, null);
        ImageView ivIcon = view.findViewById(R.id.ivDialogIcon);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TimePicker picker = view.findViewById(R.id.timePicker);
        MaterialButton btnCancel = view.findViewById(R.id.btnDialogCancel);
        MaterialButton btnSave = view.findViewById(R.id.btnDialogConfirm);

        ivIcon.setImageResource(iconRes);
        tvTitle.setText(title);
        picker.setIs24HourView(true);
        picker.setHour(hour);
        picker.setMinute(minute);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.ThemeOverlay_PawBook_Dialog)
                .setView(view)
                .create();
        btnCancel.setOnClickListener(e -> dialog.dismiss());
        btnSave.setOnClickListener(e -> {
            dialog.dismiss();
            onPicked.accept(picker.getHour(), picker.getMinute());
        });
        show(activity, dialog);
    }

    private static void show(Activity activity, AlertDialog dialog) {
        dialog.show();

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            float density = activity.getResources().getDisplayMetrics().density;
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(screenWidth - (int) (2 * SIDE_MARGIN_DP * density), (int) (MAX_WIDTH_DP * density));
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}
