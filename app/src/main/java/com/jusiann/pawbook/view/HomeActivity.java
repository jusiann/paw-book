package com.jusiann.pawbook.view;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.User;
import com.jusiann.pawbook.controller.AuthController;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.Transitions;

/**
 * Ana ekran. Sprint 1'de yalnızca karşılama ve çıkış var, Sprint 2'de hayvan kartları gelecek.
 */
public class HomeActivity extends AppCompatActivity {

    private TextView tvAvatar;
    private TextView tvName;
    private MaterialButton btnLogout;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        authController = new AuthController(this);

        tvAvatar = findViewById(R.id.tvAvatar);
        tvName = findViewById(R.id.tvName);
        btnLogout = findViewById(R.id.btnLogout);

        User user = authController.getCurrentUser();
        if (user == null) {
            openLogin();
            return;
        }
        String displayName = user.getDisplayName();
        tvName.setText(displayName);
        // Avatarda adın ilk harfi görünür
        tvAvatar.setText(displayName.isEmpty() ? "?" : displayName.substring(0, 1).toUpperCase());

        btnLogout.setOnClickListener(e -> confirmLogout());

        if (savedInstanceState == null)
            Transitions.revealUp(findViewById(R.id.greetingRow), findViewById(R.id.emptyCard));
    }

    // ÇIKIŞ
    private void confirmLogout() {
        AppDialog.confirm(this, R.drawable.ic_logout, R.string.logout_title, R.string.logout_message,
                R.string.btn_logout, this::logout);
    }

    private void logout() {
        btnLogout.setEnabled(false);
        authController.logout(() -> {
            Toast.makeText(this, R.string.logout_done, Toast.LENGTH_SHORT).show();
            openLogin();
        });
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Transitions.startWithFade(this, intent);
    }
}
