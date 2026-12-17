package com.jusiann.pawbook.view.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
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
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.FormActivity;
import com.jusiann.pawbook.view.MainActivity;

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
    private MaterialButton btnGuest;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_login, true);

        authController = new AuthController(this);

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
        btnGuest = findViewById(R.id.btnGuest);

        btnLogin.setOnClickListener(e -> login());
        btnGuest.setOnClickListener(e -> {
            authController.loginAsGuest();
            openHome();
        });
        btnLanguage.setOnClickListener(e -> Language.toggle());
        tvGoRegister.setOnClickListener(e ->
                Animations.startWithLogo(this, new Intent(this, RegisterActivity.class), ivLogo, tvAppName));
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE)
                return false;
            login();
            return true;
        });

        if (savedInstanceState == null) {
            Animations.revealUp(findViewById(R.id.formContainer), findViewById(R.id.footer));
            askNotificationPermission();
        }

        setupForm(btnLogin, pbLoading, tilEmail, tilPassword);
    }

    // SIGN IN
    private void login() {
        String email = Forms.text(etEmail);
        String password = Forms.raw(etPassword);

        Integer emailError = null;
        if (email.isEmpty())
            emailError = R.string.err_email_empty;
        else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches())
            emailError = R.string.err_email_invalid;
        boolean valid = Forms.showError(tilEmail, emailError)
                & Forms.showError(tilPassword, password.isEmpty() ? R.string.err_password_empty : null);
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
        Animations.startWithFade(this, intent);
    }
}
