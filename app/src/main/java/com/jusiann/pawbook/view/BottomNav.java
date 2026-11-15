package com.jusiann.pawbook.view;

import android.app.ActivityOptions;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.jusiann.pawbook.R;

/**
 * Alt menünün ortak davranışı. Ana ekran yığının altında durur: Takvim onun üstüne açılır,
 * Hayvanlar sekmesine basınca kapanır. Geçişlerde animasyon yoktur, sekme değişimi gibi görünür.
 */
final class BottomNav {

    private BottomNav() {
    }

    /** Ekranın düzenindeki bottomNav'ı kurar. selectedItemId bu ekranın kendi sekmesidir. */
    // overridePendingTransition yeni sürümlerde eskidi; yerine gelen metot Android 14+ ister, minSdk 26'da bu kullanılır
    @SuppressWarnings("deprecation")
    static void setup(AppCompatActivity activity, int selectedItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNav);
        // Simgenin arkasındaki hap biçimli zemin kullanılmaz
        nav.setItemActiveIndicatorEnabled(false);
        nav.setSelectedItemId(selectedItemId);
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == selectedItemId)
                return true;
            if (item.getItemId() == R.id.nav_calendar) {
                activity.startActivity(new Intent(activity, CalendarActivity.class),
                        ActivityOptions.makeCustomAnimation(activity, 0, 0).toBundle());
            } else {
                activity.finish();
                activity.overridePendingTransition(0, 0);
            }
            // Seçim değişmez: her ekran kendi sekmesini seçili gösterir
            return false;
        });
    }
}
