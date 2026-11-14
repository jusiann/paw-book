package com.jusiann.pawbook.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.util.Forms;
import com.jusiann.pawbook.util.Language;
import com.jusiann.pawbook.util.Transitions;
import com.jusiann.pawbook.util.Validators;

/**
 * Kayıt ekranı: ad, e-posta ve şifreyi doğrular, Supabase Auth'ta hesap açar.
 */
public class RegisterActivity extends AppCompatActivity {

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
    // Ekranın açıldığı dil: dil değişip ekran yeniden kurulunca karşılaştırmak için
    private String createdLanguage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        authController = new AuthController(this);
        createdLanguage = Language.current();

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

        if (savedInstanceState == null)
            Transitions.revealUp(findViewById(R.id.formContainer), findViewById(R.id.footer));

        Forms.clearErrorOnInput(tilName, tilEmail, tilPassword, tilPasswordConfirm);
        btnRegister.setOnClickListener(e -> register());
        // Geri dönüşte logo ve ad giriş ekranına kayarak döner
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

    // KAYIT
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
            // E-posta onayı açıksa oturum açılmaz, kullanıcı giriş ekranına döner
            Toast.makeText(this, R.string.register_success, Toast.LENGTH_LONG).show();
            supportFinishAfterTransition();
        }, this::showError);
    }

    private void showError(int messageRes) {
        setLoading(false);
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Transitions.startWithFade(this, intent);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(Language.STATE_KEY, createdLanguage);
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        // Hata mesajları burada geri yüklenir; dil değiştiyse eski dildeki mesajlar silinir
        if (!Language.current().equals(savedInstanceState.getString(Language.STATE_KEY)))
            Forms.clearErrors(tilName, tilEmail, tilPassword, tilPasswordConfirm);
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
