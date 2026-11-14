package com.jusiann.pawbook.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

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
 * Giriş ekranı: e-posta ve şifreyi doğrular, Supabase Auth ile oturum açar.
 */
public class LoginActivity extends AppCompatActivity {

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
    // Ekranın açıldığı dil: dil değişip ekran yeniden kurulunca karşılaştırmak için
    private String createdLanguage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            // Klavye açılınca alt boşluk klavye kadar büyür, alanlar klavyenin altında kalmaz
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        authController = new AuthController(this);
        createdLanguage = Language.current();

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

        // Döndürmede yeniden oynatılmaz, yalnızca ekran ilk açıldığında
        if (savedInstanceState == null)
            Transitions.revealUp(findViewById(R.id.formContainer), findViewById(R.id.footer));

        Forms.clearErrorOnInput(tilEmail, tilPassword);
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

    // GİRİŞ
    private void login() {
        String email = Forms.text(etEmail);
        String password = Forms.raw(etPassword);

        // Tüm alanlar kontrol edilsin diye & kullanıldı, ilk hatada durmaz
        boolean valid = Forms.showError(tilEmail, Validators.validateEmail(email))
                & Forms.showError(tilPassword, Validators.validatePasswordFilled(password));
        if (!valid)
            return;

        Forms.hideKeyboard(btnLogin);
        setLoading(true);
        authController.login(email, password, this::openHome, this::showError);
    }

    private void showError(int messageRes) {
        setLoading(false);
        Snackbar.make(findViewById(R.id.main), messageRes, Snackbar.LENGTH_LONG).show();
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        // Geri tuşuyla giriş ekranına dönülmesin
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
            Forms.clearErrors(tilEmail, tilPassword);
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
