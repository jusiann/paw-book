package com.jusiann.pawbook.view.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Language;
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.FormActivity;
import com.jusiann.pawbook.view.MainActivity;

public class RegisterActivity extends FormActivity {
    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnRegister;
    private ProgressBar pbLoading;
    private TextView tvGoLogin;
    private MaterialButton btnBack;
    private MaterialButton btnLanguage;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_register, true);

        authController = new AuthController(this);

        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        pbLoading = findViewById(R.id.pbLoading);
        tvGoLogin = findViewById(R.id.tvGoLogin);
        btnBack = findViewById(R.id.btnBack);
        btnLanguage = findViewById(R.id.btnLanguage);

        btnRegister.setOnClickListener(e -> register());
        tvGoLogin.setOnClickListener(e -> supportFinishAfterTransition());
        btnBack.setOnClickListener(e -> supportFinishAfterTransition());
        btnLanguage.setOnClickListener(e -> Language.toggle());
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE)
                return false;
            register();
            return true;
        });

        if (savedInstanceState == null)
            Animations.revealUp(findViewById(R.id.formContainer), findViewById(R.id.footer));

        setupForm(btnRegister, pbLoading, tilName, tilEmail, tilPassword);
    }

    // REGISTER
    private void register() {
        String name = Forms.text(etName);
        String email = Forms.text(etEmail);
        String password = Forms.raw(etPassword);

        Integer emailError = null;
        if (email.isEmpty())
            emailError = R.string.err_email_empty;
        else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches())
            emailError = R.string.err_email_invalid;
        Integer passwordError = null;
        if (password.isEmpty())
            passwordError = R.string.err_password_empty;
        else if (password.length() < 6)
            passwordError = R.string.err_password_short;
        boolean valid = Forms.showError(tilName, name.isEmpty() ? R.string.err_name_empty : null)
                & Forms.showError(tilEmail, emailError)
                & Forms.showError(tilPassword, passwordError);
        if (!valid)
            return;

        Forms.hideKeyboard(btnRegister);
        setLoading(true);
        authController.register(name, email, password, loggedIn -> {
            if (!isScreenAlive())
                return;
            if (loggedIn) {
                openHome();
                return;
            }
            AppToast.show(this, R.string.register_success);
            supportFinishAfterTransition();
        }, this::showError);
    }

    private void openHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Animations.startWithFade(this, intent);
    }
}
