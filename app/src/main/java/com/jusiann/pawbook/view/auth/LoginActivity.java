package com.jusiann.pawbook.view.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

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

public class LoginActivity extends FormActivity {
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private ProgressBar pbLoading;
    private TextView tvGoRegister;
    private ImageView ivLogo;
    private TextView tvAppName;
    private MaterialButton btnLanguage;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_login, true);

        authController = new AuthController(this);

        bindViews();
        setupListeners();

        if (savedInstanceState == null) {
            Transitions.revealUp(findViewById(R.id.formContainer), findViewById(R.id.footer));
            askNotificationPermission();
        }

        setupForm(btnLogin, pbLoading, tilEmail, tilPassword);
    }

    private void bindViews() {
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        pbLoading = findViewById(R.id.pbLoading);
        tvGoRegister = findViewById(R.id.tvGoRegister);
        ivLogo = findViewById(R.id.ivLogo);
        tvAppName = findViewById(R.id.tvAppName);
        btnLanguage = findViewById(R.id.btnLanguage);
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(e -> login());
        btnLanguage.setOnClickListener(e -> Language.toggle());
        tvGoRegister.setOnClickListener(e ->
                Transitions.startWithLogo(this, new Intent(this, RegisterActivity.class), ivLogo, tvAppName));
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE)
                return false;
            login();
            return true;
        });
    }

    // SIGN IN
    private void login() {
        String email = Forms.text(etEmail);
        String password = Forms.raw(etPassword);

        boolean valid = Forms.showError(tilEmail, Validators.validateEmail(email))
                & Forms.showError(tilPassword, Validators.validatePasswordFilled(password));
        if (!valid)
            return;

        Forms.hideKeyboard(btnLogin);
        setLoading(true);
        authController.login(email, password, this::openHome, this::showError);
    }

    private void openHome() {
        if (!isScreenAlive())
            return;
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Transitions.startWithFade(this, intent);
    }
}
