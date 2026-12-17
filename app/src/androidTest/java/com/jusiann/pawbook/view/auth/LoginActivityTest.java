package com.jusiann.pawbook.view.auth;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertEquals;

import android.Manifest;
import android.os.Build;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.textfield.TextInputLayout;
import com.jusiann.pawbook.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

// Yalnızca form doğrulaması denenir; geçersiz form ağa istek atmaz
@RunWith(AndroidJUnit4.class)
public class LoginActivityTest {
    private ActivityScenario<LoginActivity> scenario;

    @Before
    public void setUp() {
        // İzin penceresi açılırsa tıklamaları kapatır
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(
                    InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName(),
                    Manifest.permission.POST_NOTIFICATIONS);
        scenario = ActivityScenario.launch(LoginActivity.class);
    }

    @After
    public void tearDown() {
        scenario.close();
    }

    private void assertError(int fieldId, int messageRes) {
        scenario.onActivity(activity -> {
            TextInputLayout field = activity.findViewById(fieldId);
            CharSequence error = field.getError();
            assertEquals(messageRes == 0 ? null : activity.getString(messageRes),
                    error == null ? null : error.toString());
        });
    }

    @Test
    public void emptyFormShowsBothErrors() {
        onView(withId(R.id.etEmail)).perform(replaceText(""));
        onView(withId(R.id.etPassword)).perform(replaceText(""));
        closeSoftKeyboard();
        onView(withId(R.id.btnLogin)).perform(click());

        assertError(R.id.tilEmail, R.string.err_email_empty);
        assertError(R.id.tilPassword, R.string.err_password_empty);
    }

    @Test
    public void invalidEmailIsRejected() {
        onView(withId(R.id.etEmail)).perform(replaceText("pawbook"));
        onView(withId(R.id.etPassword)).perform(replaceText("123456"));
        closeSoftKeyboard();
        onView(withId(R.id.btnLogin)).perform(click());

        assertError(R.id.tilEmail, R.string.err_email_invalid);
        assertError(R.id.tilPassword, 0);
    }

    // Kullanıcı yazmaya başlayınca eski hata kalkar
    @Test
    public void typingClearsTheError() {
        onView(withId(R.id.etEmail)).perform(replaceText(""));
        closeSoftKeyboard();
        onView(withId(R.id.btnLogin)).perform(click());
        assertError(R.id.tilEmail, R.string.err_email_empty);

        onView(withId(R.id.etEmail)).perform(replaceText("a"));
        assertError(R.id.tilEmail, 0);
    }
}
