package com.jusiann.pawbook.util;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Labeled;

import java.text.DecimalFormat;

public final class Forms {
    private Forms() {
    }

    public static String text(EditText editText) {
        return raw(editText).trim();
    }

    public static String raw(EditText editText) {
        Editable editable = editText.getText();
        return editable == null ? "" : editable.toString();
    }

    // DECIMALS
    public static double parseDecimal(String text) {
        try {
            return Double.parseDouble(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String formatDecimal(double value) {
        return new DecimalFormat("0.##").format(value);
    }

    // FIELD ERRORS
    public static boolean showError(TextInputLayout layout, Integer errorRes) {
        if (errorRes == null) {
            layout.setError(null);
            layout.setErrorEnabled(false);
            return true;
        }
        layout.setError(layout.getContext().getString(errorRes));
        return false;
    }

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

    public static void clearErrors(TextInputLayout... layouts) {
        for (TextInputLayout layout : layouts) {
            layout.setError(null);
            layout.setErrorEnabled(false);
        }
    }

    public static void hideKeyboard(View view) {
        InputMethodManager manager = (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null)
            manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    // SPINNER
    public static <T extends Labeled> ArrayAdapter<String> spinnerAdapter(Context context, T[] options) {
        String[] labels = new String[options.length];
        for (int i = 0; i < options.length; i++)
            labels[i] = options[i].getLabel(context);
        return new ArrayAdapter<>(context, R.layout.item_spinner, labels);
    }
}
