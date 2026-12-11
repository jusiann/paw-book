package com.jusiann.pawbook.view.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Language;
import com.jusiann.pawbook.util.Transitions;
import com.jusiann.pawbook.util.Validators;
import com.jusiann.pawbook.view.common.FormActivity;
import com.jusiann.pawbook.view.main.MainActivity;

public class RegisterActivity extends FormActivity {
    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilPasswordConfirm;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etPasswordConfirm;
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

        bindViews();
        setupListeners();

        if (savedInstanceState == null)
            Transitions.revealUp(findViewById(R.id.formContainer), findViewById(R.id.footer));

        setupForm(btnRegister, pbLoading, tilName, tilEmail, tilPassword, tilPasswordConfirm);
    }

    private void bindViews() {
        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilPasswordConfirm = findViewById(R.id.tilPasswordConfirm);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etPasswordConfirm = findViewById(R.id.etPasswordConfirm);
        btnRegister = findViewById(R.id.btnRegister);
        pbLoading = findViewById(R.id.pbLoading);
        tvGoLogin = findViewById(R.id.tvGoLogin);
        btnBack = findViewById(R.id.btnBack);
        btnLanguage = findViewById(R.id.btnLanguage);
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(e -> register());
        tvGoLogin.setOnClickListener(e -> supportFinishAfterTransition());
        btnBack.setOnClickListener(e -> supportFinishAfterTransition());
        btnLanguage.setOnClickListener(e -> Language.toggle());
        etPasswordConfirm.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE)
                return false;
            register();
            return true;
        });
    }

    // REGISTER
    private void register() {
        String name = Forms.text(etName);
        String email = Forms.text(etEmail);
        String password = Forms.raw(etPassword);
        String confirm = Forms.raw(etPasswordConfirm);

        boolean valid = Forms.showError(tilName, Validators.validateName(name))
                & Forms.showError(tilEmail, Validators.validateEmail(email))
                & Forms.showError(tilPassword, Validators.validateNewPassword(password))
                & Forms.showError(tilPasswordConfirm, Validators.validatePasswordMatch(password, confirm));
        if (!valid)
            return;

        Forms.hideKeyboard(btnRegister);
        setLoading(true);
        authController.register(name, email, password, loggedIn -> {
            if (loggedIn) {
                openHome();
                return;
            }
            Toast.makeText(this, R.string.register_success, Toast.LENGTH_LONG).show();
            supportFinishAfterTransition();
        }, this::showError);
    }

    private void openHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Transitions.startWithFade(this, intent);
    }
}
