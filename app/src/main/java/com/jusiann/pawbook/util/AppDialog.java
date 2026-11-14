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

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;

/**
 * Uygulamanın ortak onay penceresi.
 * AlertDialog'un içine kendi tasarımımızı (dialog_confirm.xml) koyar: ortalı simge, büyük başlık, açıklama, iki buton.
 * Çıkış, silme gibi geri alınamayan işlemlerden önce kullanılır.
 */
public final class AppDialog {

    // Geniş ekranlarda pencere bundan daha geniş olmaz
    private static final int MAX_WIDTH_DP = 400;
    private static final int SIDE_MARGIN_DP = 24;

    private AppDialog() {
    }

    /**
     * Onay penceresi açar. Onay butonuna basılırsa onConfirm çalışır, vazgeçince pencere kapanır.
     * iconRes 0 verilirse simge gösterilmez.
     */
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

        dialog.show();

        // Kartın köşeleri görünsün diye pencere zemini şeffaf, genişlik ekrana göre ayarlanır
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
