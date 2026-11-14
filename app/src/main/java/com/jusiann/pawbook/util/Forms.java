package com.jusiann.pawbook.util;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;

import java.text.DecimalFormat;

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

    // ONDALIK SAYILAR
    /** Hem noktalı hem virgüllü yazımı kabul eder ("4.5", "4,5"). Sayı değilse 0 döner. */
    public static double parseDecimal(String text) {
        try {
            return Double.parseDouble(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Gereksiz sıfırları atar, cihazın ondalık ayracını kullanır: 4.50 → "4,5", 38.0 → "38". */
    public static String formatDecimal(double value) {
        return new DecimalFormat("0.##").format(value);
    }

    // ALAN HATALARI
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

    /** Kullanıcı alana yazmaya başlayınca altındaki hata mesajı kalkar. */
    public static void clearErrorOnInput(TextInputLayout... layouts) {
        for (TextInputLayout layout : layouts) {
            EditText editText = layout.getEditText();
            if (editText == null)
                continue;
            editText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence text, int start, int before, int count) {
                    if (layout.getError() != null)
                        clearErrors(layout);
                }

                @Override
                public void afterTextChanged(Editable text) {
                }
            });
        }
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
