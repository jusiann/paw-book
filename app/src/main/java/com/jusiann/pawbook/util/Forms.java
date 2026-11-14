package com.jusiann.pawbook.util;

import android.content.Context;
import android.text.Editable;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;

/**
 * Form alanları için küçük yardımcılar.
 */
public final class Forms {

    private Forms() {
    }

    /** Alanın metnini baştaki ve sondaki boşluklar kırpılmış olarak döndürür. */
    public static String text(EditText editText) {
        return raw(editText).trim();
    }

    /** Şifre gibi kırpılmaması gereken alanlar için. */
    public static String raw(EditText editText) {
        Editable editable = editText.getText();
        return editable == null ? "" : editable.toString();
    }

    /** Hata varsa alanın altında gösterir, yoksa temizler. Alan geçerliyse true döner. */
    public static boolean showError(TextInputLayout layout, Integer errorRes) {
        if (errorRes == null) {
            // Hata yoksa altındaki boşluk da kaldırılır, alanlar arası mesafe eski haline döner
            layout.setError(null);
            layout.setErrorEnabled(false);
            return true;
        }
        layout.setError(layout.getContext().getString(errorRes));
        return false;
    }

    /** Alanların altındaki hata mesajlarını siler. Dil değişince eski dildeki mesajlar kalmasın diye. */
    public static void clearErrors(TextInputLayout... layouts) {
        for (TextInputLayout layout : layouts) {
            layout.setError(null);
            layout.setErrorEnabled(false);
        }
    }

    /** Klavyeyi kapatır. Form gönderilirken çağrılır, yoksa sonuç mesajı klavyenin arkasında kalır. */
    public static void hideKeyboard(View view) {
        InputMethodManager manager = (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null)
            manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}
