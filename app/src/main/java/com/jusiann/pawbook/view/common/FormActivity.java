package com.jusiann.pawbook.view.common;

import android.os.Bundle;
import android.view.View;

import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Language;

public abstract class FormActivity extends BaseActivity {
    private static final String STATE_LANGUAGE = "language";

    private View submitButton;
    private View loadingView;
    private TextInputLayout[] fields;
    private String createdLanguage;

    protected void setupForm(View submitButton, View loadingView, TextInputLayout... fields) {
        this.submitButton = submitButton;
        this.loadingView = loadingView;
        this.fields = fields;
        createdLanguage = Language.current();
        Forms.clearErrorOnInput(fields);
    }

    protected void setLoading(boolean loading) {
        submitButton.setEnabled(!loading);
        loadingView.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    @Override
    public void showError(int messageRes) {
        if (!isScreenAlive())
            return;
        setLoading(false);
        super.showError(messageRes);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_LANGUAGE, createdLanguage);
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        if (!Language.current().equals(savedInstanceState.getString(STATE_LANGUAGE)))
            Forms.clearErrors(fields);
    }
}
